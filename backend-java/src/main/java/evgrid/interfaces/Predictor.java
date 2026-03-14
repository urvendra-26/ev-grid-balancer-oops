package evgrid.interfaces;

import evgrid.model.GridLoad;
import java.time.LocalDateTime;

/**
 * ABSTRACTION: Predictor interface defines a contract for all forecasting models.
 * Any class that wants to predict grid load MUST implement this interface.
 * This allows us to swap between Prophet, XGBoost, or Ensemble models seamlessly.
 */
public interface Predictor {

    /**
     * Predict the grid load at a given date/time.
     * @param dateTime the target timestamp to predict for
     * @return GridLoad object with predicted load value and classification
     */
    GridLoad predict(LocalDateTime dateTime);

    /**
     * Get the name/type of this predictor.
     * @return predictor name (e.g., "Prophet", "XGBoost", "Ensemble")
     */
    String getPredictorName();
}
