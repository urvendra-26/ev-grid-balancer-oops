package evgrid.service;

import evgrid.interfaces.Predictor;
import evgrid.model.GridLoad;
import evgrid.model.FestivalCalendar;

import java.time.LocalDateTime;
import java.util.List;

/**
 * COMPOSITION + POLYMORPHISM:
 * EnsemblePredictor USES (composition) multiple Predictor objects and averages
 * their outputs. This is a powerful OOP pattern — the ensemble doesn't care
 * WHAT each predictor is, it just calls predict() on each one (Polymorphism).
 *
 * Example: [ProphetPredictor, XGBoostPredictor] → average → final prediction
 */
public class EnsemblePredictor implements Predictor {

    // Composition: holds a list of ANY Predictor implementations
    private final List<Predictor> predictors;
    private final FestivalCalendar festivalCalendar;

    public EnsemblePredictor(List<Predictor> predictors, FestivalCalendar festivalCalendar) {
        this.predictors       = predictors;
        this.festivalCalendar = festivalCalendar;
    }

    /**
     * Average predictions from all component predictors.
     * POLYMORPHISM: each predictor.predict() call may execute entirely different
     * code underneath (Prophet vs XGBoost vs Heuristic), but they all return GridLoad.
     */
    @Override
    public GridLoad predict(LocalDateTime dateTime) {
        if (predictors.isEmpty()) {
            return FallbackPredictor.predictHeuristic(dateTime, festivalCalendar);
        }

        // Collect all load predictions
        double totalLoadKW = 0.0;
        double capacityKW = 15000.0;

        for (Predictor predictor : predictors) {
            // POLYMORPHISM: this single line calls different implementations
            GridLoad result = predictor.predict(dateTime);
            totalLoadKW += result.getLoadKW();
            capacityKW   = result.getMaxCapacityKW();
        }

        double avgLoadKW = totalLoadKW / predictors.size();
        boolean isFestival = festivalCalendar.isFestival(dateTime.toLocalDate());
        String festivalName = festivalCalendar.getFestivalName(dateTime.toLocalDate());

        return new GridLoad(dateTime, avgLoadKW, capacityKW, isFestival, festivalName);
    }

    @Override
    public String getPredictorName() {
        return "Ensemble (Prophet + XGBoost)";
    }
}
