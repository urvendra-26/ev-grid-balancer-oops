package evgrid.model;

/**
 * ENCAPSULATION: ChargingStation represents a public EV charging point.
 * Location, availability, and type are all private and controlled via getters/setters.
 */
public class ChargingStation {

    private String stationId;
    private String name;
    private double latitude;
    private double longitude;
    private String type;           // "AC_SLOW", "AC_FAST", "DC_FAST"
    private int totalPorts;
    private int availablePorts;
    private double pricePerKWh;    // ₹ per kWh
    private String address;
    private boolean isOperational;

    public ChargingStation(String stationId, String name, double latitude, double longitude,
                           String type, int totalPorts, double pricePerKWh, String address) {
        this.stationId      = stationId;
        this.name           = name;
        this.latitude       = latitude;
        this.longitude      = longitude;
        this.type           = type;
        this.totalPorts     = totalPorts;
        this.availablePorts = totalPorts; // start as fully available
        this.pricePerKWh    = pricePerKWh;
        this.address        = address;
        this.isOperational  = true;
    }

    /**
     * Calculate approximate distance from a given location (Haversine formula).
     * @param lat user's latitude
     * @param lng user's longitude
     * @return distance in kilometers
     */
    public double distanceFrom(double lat, double lng) {
        final double R = 6371.0; // Earth radius in km
        double dLat = Math.toRadians(this.latitude - lat);
        double dLng = Math.toRadians(this.longitude - lng);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                   Math.cos(Math.toRadians(lat)) * Math.cos(Math.toRadians(this.latitude)) *
                   Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    /**
     * Get charging speed in kW based on type.
     */
    public double getChargingSpeedKW() {
        return switch (type) {
            case "AC_SLOW" -> 3.3;
            case "AC_FAST" -> 22.0;
            case "DC_FAST" -> 50.0;
            default        -> 7.4;
        };
    }

    /**
     * Estimate time to charge from currentKWh to full for a given vehicle.
     * @param currentKWh  current battery level
     * @param capacityKWh total battery capacity
     * @return estimated time in minutes
     */
    public int estimateChargeTimeMinutes(double currentKWh, double capacityKWh) {
        double kwhNeeded = capacityKWh - currentKWh;
        return (int) ((kwhNeeded / getChargingSpeedKW()) * 60);
    }

    // --- Getters ---
    public String  getStationId()      { return stationId; }
    public String  getName()           { return name; }
    public double  getLatitude()       { return latitude; }
    public double  getLongitude()      { return longitude; }
    public String  getType()           { return type; }
    public int     getTotalPorts()     { return totalPorts; }
    public int     getAvailablePorts() { return availablePorts; }
    public double  getPricePerKWh()    { return pricePerKWh; }
    public String  getAddress()        { return address; }
    public boolean isOperational()     { return isOperational; }

    // --- Setters ---
    public void setAvailablePorts(int ports)     { this.availablePorts = Math.max(0, ports); }
    public void setOperational(boolean status)   { this.isOperational = status; }

    @Override
    public String toString() {
        return String.format("ChargingStation{%s | %s | %.4f,%.4f | %d/%d ports | ₹%.1f/kWh}",
                name, type, latitude, longitude, availablePorts, totalPorts, pricePerKWh);
    }
}
