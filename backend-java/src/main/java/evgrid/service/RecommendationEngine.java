package evgrid.service;

import evgrid.interfaces.ChargingStrategy;
import evgrid.interfaces.Predictor;
import evgrid.model.*;

import java.time.LocalDateTime;

/**
 * RecommendationEngine orchestrates the core logic of the EV Grid Balancer.
 * It combines prediction, classification, and charging strategy selection
 * to generate actionable recommendations for users.
 *
 * OOP Concept: This is a FACADE — it hides the complexity of multiple
 * interacting objects (Predictor, ChargingStrategy, ChargingWindowOptimizer)
 * behind a simple interface. It also uses DEPENDENCY INJECTION.
 */
public class RecommendationEngine {

    private final Predictor predictor;                    // Which ML model to use
    private final ChargingWindowOptimizer windowOptimizer; // For finding best windows
    private final FestivalCalendar festivalCalendar;

    public RecommendationEngine(Predictor predictor,
                                ChargingWindowOptimizer windowOptimizer,
                                FestivalCalendar festivalCalendar) {
        this.predictor        = predictor;
        this.windowOptimizer  = windowOptimizer;
        this.festivalCalendar = festivalCalendar;
    }

    /**
     * Generate a charging recommendation for right now.
     * Considers current load, festival status, and next optimal window.
     *
     * @param charger  the user's charging strategy (Fast, Slow, or SmartHome)
     * @return ChargingRecommendation with all advice
     */
    public ChargingRecommendation recommend(ChargingStrategy charger) {
        LocalDateTime now = LocalDateTime.now();

        // Get current predicted load (POLYMORPHISM — predictor could be any model)
        GridLoad currentLoad = predictor.predict(now);
        LoadLevel level       = currentLoad.getLevel();

        // Get recommended charging rate from the strategy (POLYMORPHISM)
        double rate = charger.getChargingRate(currentLoad);

        // Find best upcoming charging window
        ChargingWindowOptimizer.ChargingWindow bestWindow =
                windowOptimizer.getBestOvernightWindow(now);

        // Festival note
        String festivalNote = "";
        if (currentLoad.isFestivalDay()) {
            festivalNote = " 🎉 Festival (" + currentLoad.getFestivalName() +
                           ") is causing elevated grid load.";
        }

        // Build recommendation
        boolean chargeNow;
        String advice;
        int greenBonus;

        switch (level) {
            case LOW -> {
                chargeNow  = true;
                advice     = "✅ GREAT TIME TO CHARGE! Grid load is low. Full-speed charging recommended." + festivalNote;
                greenBonus = 50;
            }
            case MEDIUM -> {
                chargeNow  = false;
                advice     = "🟡 Consider charging later. Next best window: " +
                             bestWindow.getTimeRange() + "." + festivalNote;
                greenBonus = 20;
            }
            case HIGH -> {
                chargeNow  = false;
                advice     = "🔴 AVOID CHARGING! Grid is under heavy load. Next optimal window: " +
                             bestWindow.getTimeRange() + "." + festivalNote;
                greenBonus = 5;
            }
            default -> {
                chargeNow  = false;
                advice     = "Monitor grid status.";
                greenBonus = 0;
            }
        }

        String reason = String.format(
            "Predicted by %s | Load: %.1f%% | Rate: %.1f kW | %s",
            predictor.getPredictorName(),
            currentLoad.getLoadPercent(),
            rate,
            charger.getStrategyDescription()
        );

        return new ChargingRecommendation(
            chargeNow, advice, level, currentLoad.getLoadPercent(),
            bestWindow.getTimeRange(), rate, greenBonus, reason
        );
    }

    /**
     * Predict grid load for the next N hours and return the array.
     * Useful for heatmap and forecast chart in the dashboard.
     * @param hours number of hours to forecast
     * @return array of GridLoad predictions
     */
    public GridLoad[] forecastNextHours(int hours) {
        GridLoad[] forecast = new GridLoad[hours];
        LocalDateTime now   = LocalDateTime.now();

        for (int i = 0; i < hours; i++) {
            LocalDateTime target = now.plusHours(i);
            forecast[i] = predictor.predict(target); // POLYMORPHISM
        }
        return forecast;
    }
}
