package evgrid.service;

import evgrid.interfaces.Predictor;
import evgrid.model.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * ChargingWindowOptimizer analyzes future grid load predictions to find
 * the OPTIMAL time windows for EV charging (lowest load periods).
 *
 * OOP Concept: Uses Predictor interface via DEPENDENCY INJECTION —
 * the optimizer doesn't care which concrete predictor is used.
 * This is Loose Coupling: a key OOP design principle.
 */
public class ChargingWindowOptimizer {

    private final Predictor predictor;  // Injected — could be Prophet, XGBoost, or Ensemble

    // A charging window: start hour, end hour, avg load
    public static class ChargingWindow {
        public final int startHour;
        public final int endHour;
        public final double avgLoadPercent;
        public final LoadLevel avgLevel;
        public final int greenPointsBonus;

        public ChargingWindow(int startHour, int endHour, double avgLoadPercent) {
            this.startHour         = startHour;
            this.endHour           = endHour;
            this.avgLoadPercent    = avgLoadPercent;
            this.avgLevel          = LoadLevel.classify(avgLoadPercent);
            // More points for charging during low load
            this.greenPointsBonus  = avgLevel == LoadLevel.LOW ? 50 :
                                     avgLevel == LoadLevel.MEDIUM ? 20 : 5;
        }

        public String getTimeRange() {
            return String.format("%02d:00 – %02d:00", startHour, endHour);
        }

        @Override
        public String toString() {
            return String.format("Window[%s | Load: %.1f%% %s | GreenBonus: +%d pts]",
                    getTimeRange(), avgLoadPercent, avgLevel, greenPointsBonus);
        }
    }

    public ChargingWindowOptimizer(Predictor predictor) {
        this.predictor = predictor;
    }

    /**
     * Find top N optimal charging windows for a given date.
     * Scans 24 hours and ranks windows by average load (lower = better).
     *
     * @param date     the target date (LocalDateTime at midnight)
     * @param topN     how many windows to return
     * @param minHours minimum window duration in hours
     * @return sorted list of charging windows (lowest load first)
     */
    public List<ChargingWindow> findOptimalWindows(LocalDateTime date, int topN, int minHours) {
        // Predict all 24 hours
        double[] hourlyLoads = new double[24];
        for (int hour = 0; hour < 24; hour++) {
            LocalDateTime target = date.withHour(hour).withMinute(0).withSecond(0);
            GridLoad prediction = predictor.predict(target); // POLYMORPHISM
            hourlyLoads[hour] = prediction.getLoadPercent();
        }

        // Slide a window of minHours width
        List<ChargingWindow> windows = new ArrayList<>();
        for (int start = 0; start <= 24 - minHours; start++) {
            double sum = 0;
            for (int h = start; h < start + minHours; h++) {
                sum += hourlyLoads[h % 24];
            }
            double avgLoad = sum / minHours;
            windows.add(new ChargingWindow(start, start + minHours, avgLoad));
        }

        // Sort by average load ascending (lowest load = best window)
        windows.sort((a, b) -> Double.compare(a.avgLoadPercent, b.avgLoadPercent));

        // Return top N
        return windows.subList(0, Math.min(topN, windows.size()));
    }

    /**
     * Get the single best window for tonight (between 00:00 and 07:00).
     * @param date reference date
     * @return best overnight window
     */
    public ChargingWindow getBestOvernightWindow(LocalDateTime date) {
        double bestAvg = Double.MAX_VALUE;
        int bestHour = 2; // Default to 2 AM

        for (int hour = 0; hour <= 6; hour++) {
            LocalDateTime target = date.withHour(hour).withMinute(0).withSecond(0);
            GridLoad prediction = predictor.predict(target);
            if (prediction.getLoadPercent() < bestAvg) {
                bestAvg  = prediction.getLoadPercent();
                bestHour = hour;
            }
        }
        return new ChargingWindow(bestHour, bestHour + 3, bestAvg);
    }
}
