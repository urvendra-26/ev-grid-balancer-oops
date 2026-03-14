package evgrid.service;

import evgrid.model.ChargingStation;
import evgrid.model.EVVehicle;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * EVRangePlanner helps users plan trips with their EV.
 * Given current charge and destination, it calculates:
 *   1. Can the vehicle reach the destination?
 *   2. How much charge remains?
 *   3. What charging stations are nearby along the route?
 *
 * OOP Concept: Demonstrates Composition — EVRangePlanner uses EVVehicle
 * and ChargingStation objects to perform complex calculations.
 */
public class EVRangePlanner {

    private final List<ChargingStation> allStations; // All known stations

    public EVRangePlanner(List<ChargingStation> allStations) {
        this.allStations = allStations;
    }

    /**
     * Result of a range planning query.
     * Encapsulates all trip planning info in one object.
     */
    public static class TripPlan {
        public final boolean canReach;
        public final double distanceKm;
        public final double currentRangeKm;
        public final double remainingRangeKm; // After reaching destination
        public final double batteryAfterTripPercent;
        public final String message;
        public final List<ChargingStation> nearbyStations;
        public final List<ChargingStation> enrouteStations;

        public TripPlan(boolean canReach, double distanceKm, double currentRangeKm,
                        EVVehicle vehicle, String message,
                        List<ChargingStation> nearbyStations,
                        List<ChargingStation> enrouteStations) {
            this.canReach              = canReach;
            this.distanceKm            = distanceKm;
            this.currentRangeKm        = currentRangeKm;
            this.remainingRangeKm      = Math.max(0, currentRangeKm - distanceKm);
            this.batteryAfterTripPercent = canReach ?
                    ((currentRangeKm - distanceKm) / currentRangeKm) *
                    vehicle.getStateOfChargePercent() : 0;
            this.message               = message;
            this.nearbyStations        = nearbyStations;
            this.enrouteStations       = enrouteStations;
        }
    }

    /**
     * Plan a trip for an EV from current location to destination.
     *
     * @param vehicle     the EV
     * @param currentLat  user's current latitude
     * @param currentLng  user's current longitude
     * @param destLat     destination latitude
     * @param destLng     destination longitude
     * @param radiusKm    radius for nearby station search
     * @return TripPlan with all trip details
     */
    public TripPlan planTrip(EVVehicle vehicle,
                             double currentLat, double currentLng,
                             double destLat, double destLng,
                             double radiusKm) {

        // Calculate straight-line distance (approximate road = 1.3x straight-line)
        double straightLineKm = haversineDistance(currentLat, currentLng, destLat, destLng);
        double estimatedRoadKm = straightLineKm * 1.3;

        double currentRangeKm = vehicle.getCurrentRangeKm();
        boolean canReach = vehicle.canReachDestination(estimatedRoadKm);

        // Find stations near destination
        List<ChargingStation> nearbyStations = allStations.stream()
                .filter(s -> s.isOperational())
                .filter(s -> s.distanceFrom(destLat, destLng) <= radiusKm)
                .sorted((a, b) -> Double.compare(
                        a.distanceFrom(destLat, destLng),
                        b.distanceFrom(destLat, destLng)))
                .collect(Collectors.toList());

        // Find stations along route (simplified: within 20km of midpoint)
        double midLat = (currentLat + destLat) / 2.0;
        double midLng = (currentLng + destLng) / 2.0;
        List<ChargingStation> enrouteStations = allStations.stream()
                .filter(s -> s.isOperational())
                .filter(s -> s.distanceFrom(midLat, midLng) <= 20.0)
                .sorted((a, b) -> Double.compare(
                        a.distanceFrom(midLat, midLng),
                        b.distanceFrom(midLat, midLng)))
                .limit(5)
                .collect(Collectors.toList());

        String message;
        if (canReach) {
            double remainingRange = currentRangeKm - estimatedRoadKm;
            message = String.format(
                "✅ Your %s can reach the destination (%.0f km)! " +
                "You'll have ~%.0f km range remaining (%.0f%% battery).",
                vehicle.getFullName(), estimatedRoadKm, remainingRange,
                (remainingRange / vehicle.getCurrentRangeKm()) * vehicle.getStateOfChargePercent());
        } else {
            double shortfallKm = estimatedRoadKm - currentRangeKm;
            message = String.format(
                "⚠️ Your %s CANNOT reach the destination (%.0f km). " +
                "You're %.0f km short. Please charge at least %.1f kWh more before departing.",
                vehicle.getFullName(), estimatedRoadKm, shortfallKm,
                vehicle.kWhNeededFor(estimatedRoadKm));
        }

        return new TripPlan(canReach, estimatedRoadKm, currentRangeKm,
                vehicle, message, nearbyStations, enrouteStations);
    }

    /**
     * Find N nearest operational charging stations from a location.
     * @param lat       user's latitude
     * @param lng       user's longitude
     * @param maxCount  max stations to return
     * @param radiusKm  search radius
     */
    public List<ChargingStation> findNearestStations(double lat, double lng,
                                                      int maxCount, double radiusKm) {
        return allStations.stream()
                .filter(ChargingStation::isOperational)
                .filter(s -> s.distanceFrom(lat, lng) <= radiusKm)
                .sorted((a, b) -> Double.compare(a.distanceFrom(lat, lng), b.distanceFrom(lat, lng)))
                .limit(maxCount)
                .collect(Collectors.toList());
    }

    // Haversine formula for great-circle distance
    private double haversineDistance(double lat1, double lng1, double lat2, double lng2) {
        final double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                   Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                   Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
