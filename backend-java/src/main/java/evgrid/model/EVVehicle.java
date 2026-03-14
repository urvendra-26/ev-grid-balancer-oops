package evgrid.model;

/**
 * ENCAPSULATION: EVVehicle encapsulates the state of an Electric Vehicle.
 * Battery capacity, current charge, and range calculations are all private
 * and only exposed via well-defined methods.
 */
public class EVVehicle {

    private String vehicleId;
    private String brand;          // e.g., "Tata Nexon EV"
    private String model;
    private double batteryCapacityKWh; // Total battery in kWh (e.g., 40.5)
    private double currentChargeKWh;   // Current charge in kWh
    private double rangePerKWh;        // km per kWh (efficiency)
    private double maxChargingRateKW;  // Max AC charging rate

    public EVVehicle(String vehicleId, String brand, String model,
                     double batteryCapacityKWh, double currentChargeKWh,
                     double rangePerKWh, double maxChargingRateKW) {
        this.vehicleId           = vehicleId;
        this.brand               = brand;
        this.model               = model;
        this.batteryCapacityKWh  = batteryCapacityKWh;
        this.currentChargeKWh    = currentChargeKWh;
        this.rangePerKWh         = rangePerKWh;
        this.maxChargingRateKW   = maxChargingRateKW;
    }

    // --- Business Logic Methods ---

    /**
     * Calculate how many km the EV can currently travel.
     * @return range in kilometers
     */
    public double getCurrentRangeKm() {
        return currentChargeKWh * rangePerKWh;
    }

    /**
     * Get state of charge as a percentage (0-100).
     * @return SoC percentage
     */
    public double getStateOfChargePercent() {
        return (currentChargeKWh / batteryCapacityKWh) * 100.0;
    }

    /**
     * Simulate adding charge after a charging session.
     * @param kwhAdded kWh added during the session
     */
    public void addCharge(double kwhAdded) {
        this.currentChargeKWh = Math.min(batteryCapacityKWh, currentChargeKWh + kwhAdded);
    }

    /**
     * Check if the vehicle can reach a destination.
     * @param distanceKm distance to destination in km
     * @return true if vehicle has enough charge
     */
    public boolean canReachDestination(double distanceKm) {
        return getCurrentRangeKm() >= distanceKm;
    }

    /**
     * Calculate kWh needed to reach a destination from current charge.
     * @param distanceKm distance to travel
     * @return kWh needed (negative if already sufficient)
     */
    public double kWhNeededFor(double distanceKm) {
        double kwhForTrip = distanceKm / rangePerKWh;
        return kwhForTrip - currentChargeKWh;
    }

    // --- Getters (Encapsulation) ---
    public String getVehicleId()             { return vehicleId; }
    public String getBrand()                 { return brand; }
    public String getModel()                 { return model; }
    public double getBatteryCapacityKWh()    { return batteryCapacityKWh; }
    public double getCurrentChargeKWh()      { return currentChargeKWh; }
    public double getRangePerKWh()           { return rangePerKWh; }
    public double getMaxChargingRateKW()     { return maxChargingRateKW; }
    public String getFullName()              { return brand + " " + model; }

    @Override
    public String toString() {
        return String.format("EVVehicle{%s %s | Charge: %.1f/%.1f kWh (%.0f%%) | Range: %.0f km}",
                brand, model, currentChargeKWh, batteryCapacityKWh,
                getStateOfChargePercent(), getCurrentRangeKm());
    }
}
