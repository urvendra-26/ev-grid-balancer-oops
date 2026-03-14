package evgrid.model;

import java.time.LocalDateTime;

/**
 * ENCAPSULATION: ChargingSession records details of a single EV charge event.
 * Once a session is ended, its data is immutable (no setters for core fields).
 */
public class ChargingSession {

    private String sessionId;
    private String userId;
    private String stationId;        // null if home charging
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private double kwhConsumed;      // Energy drawn from grid
    private double avgLoadPercent;   // Avg grid load during session
    private double co2SavedKg;       // CO2 saved vs petrol equivalent
    private int greenPointsEarned;   // Points awarded
    private boolean isSmartCharged;  // Was smart charging used?

    // CO2 emission factor: 0.82 kg CO2/kWh for Indian grid (avg)
    // Petrol car: ~2.31 kg CO2/litre, avg 15 km/litre, EV avg 6 km/kWh
    // So per kWh charged: EV saves (6/15)*2.31 - 0.82 ≈ 0.11 kg (simplified approach)
    private static final double CO2_SAVED_PER_KWH = 0.5; // kg of CO2 avoided per kWh (vs petrol)

    public ChargingSession(String sessionId, String userId, String stationId,
                           LocalDateTime startTime, LocalDateTime endTime,
                           double kwhConsumed, double avgLoadPercent, boolean isSmartCharged) {
        this.sessionId       = sessionId;
        this.userId          = userId;
        this.stationId       = stationId;
        this.startTime       = startTime;
        this.endTime         = endTime;
        this.kwhConsumed     = kwhConsumed;
        this.avgLoadPercent  = avgLoadPercent;
        this.isSmartCharged  = isSmartCharged;

        // Calculate CO2 saved
        this.co2SavedKg = kwhConsumed * CO2_SAVED_PER_KWH;

        // Award green points:
        // 1 point per kWh, +50% bonus if smart charged during LOW load
        int basePoints = (int) kwhConsumed;
        if (isSmartCharged && avgLoadPercent < 40) {
            basePoints = (int) (basePoints * 1.5);
        }
        this.greenPointsEarned = basePoints;
    }

    // --- Getters ---
    public String getSessionId()        { return sessionId; }
    public String getUserId()           { return userId; }
    public String getStationId()        { return stationId; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime()   { return endTime; }
    public double getKwhConsumed()      { return kwhConsumed; }
    public double getAvgLoadPercent()   { return avgLoadPercent; }
    public double getCo2SavedKg()       { return co2SavedKg; }
    public int getGreenPointsEarned()   { return greenPointsEarned; }
    public boolean isSmartCharged()     { return isSmartCharged; }

    /**
     * Duration of session in minutes.
     */
    public long getDurationMinutes() {
        return java.time.Duration.between(startTime, endTime).toMinutes();
    }

    @Override
    public String toString() {
        return String.format("ChargingSession{%s | %.2f kWh | CO2 saved: %.2f kg | Points: %d | Smart: %s}",
                sessionId, kwhConsumed, co2SavedKg, greenPointsEarned, isSmartCharged);
    }
}
