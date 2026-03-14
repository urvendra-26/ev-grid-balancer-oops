package evgrid.model;

/**
 * ENCAPSULATION: ChargingRecommendation wraps the output of the recommendation engine.
 * Bundles advice, predicted load, optimal windows, and smart charging rate.
 */
public class ChargingRecommendation {

    private boolean shouldChargeNow;
    private String advice;
    private LoadLevel currentLevel;
    private double currentLoadPercent;
    private String nextOptimalWindow; // e.g., "02:00 – 05:00"
    private double recommendedChargingRateKW;
    private int estimatedGreenPointsBonus;
    private String reason; // Detailed reason for recommendation

    public ChargingRecommendation(boolean shouldChargeNow, String advice,
                                  LoadLevel currentLevel, double currentLoadPercent,
                                  String nextOptimalWindow, double recommendedChargingRateKW,
                                  int estimatedGreenPointsBonus, String reason) {
        this.shouldChargeNow            = shouldChargeNow;
        this.advice                     = advice;
        this.currentLevel               = currentLevel;
        this.currentLoadPercent         = currentLoadPercent;
        this.nextOptimalWindow          = nextOptimalWindow;
        this.recommendedChargingRateKW  = recommendedChargingRateKW;
        this.estimatedGreenPointsBonus  = estimatedGreenPointsBonus;
        this.reason                     = reason;
    }

    // --- Getters ---
    public boolean isShouldChargeNow()           { return shouldChargeNow; }
    public String getAdvice()                    { return advice; }
    public LoadLevel getCurrentLevel()           { return currentLevel; }
    public double getCurrentLoadPercent()        { return currentLoadPercent; }
    public String getNextOptimalWindow()         { return nextOptimalWindow; }
    public double getRecommendedChargingRateKW() { return recommendedChargingRateKW; }
    public int getEstimatedGreenPointsBonus()    { return estimatedGreenPointsBonus; }
    public String getReason()                    { return reason; }

    @Override
    public String toString() {
        return String.format("Recommendation{chargeNow=%s | %s | Rate: %.1f kW | Window: %s}",
                shouldChargeNow, currentLevel, recommendedChargingRateKW, nextOptimalWindow);
    }
}
