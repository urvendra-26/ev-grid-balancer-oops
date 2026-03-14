package evgrid.service;

import evgrid.interfaces.Predictor;
import evgrid.model.GridLoad;
import evgrid.model.FestivalCalendar;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * POLYMORPHISM:
 * XGBoostPredictor also implements the Predictor interface — same contract as
 * ProphetPredictor. Client code calls predictor.predict(dateTime) without
 * knowing or caring which model is actually running underneath.
 *
 * XGBoost uses feature engineering (hour, dow, month, season, festival flag)
 * to predict load rather than time-series decomposition.
 */
public class XGBoostPredictor implements Predictor {

    private final String mlServiceUrl;
    private final FestivalCalendar festivalCalendar;
    private final HttpClient httpClient;

    public XGBoostPredictor(String mlServiceUrl, FestivalCalendar festivalCalendar) {
        this.mlServiceUrl     = mlServiceUrl;
        this.festivalCalendar = festivalCalendar;
        this.httpClient       = HttpClient.newHttpClient();
    }

    /**
     * Predict grid load using the XGBoost model via Python Flask API.
     * Falls back to heuristic model if Python service is unavailable.
     */
    @Override
    public GridLoad predict(LocalDateTime dateTime) {
        try {
            String isoTime = dateTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            boolean isFestival = festivalCalendar.isFestival(dateTime.toLocalDate());
            String url = mlServiceUrl + "/predict?datetime=" + isoTime
                       + "&model=xgboost&is_festival=" + (isFestival ? 1 : 0);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .timeout(java.time.Duration.ofSeconds(10))
                    .build();

            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
                double loadKW     = json.get("load_kw").getAsDouble();
                double capacityKW = json.has("capacity_kw") ? json.get("capacity_kw").getAsDouble() : 15000.0;
                String festivalName = festivalCalendar.getFestivalName(dateTime.toLocalDate());

                return new GridLoad(dateTime, loadKW, capacityKW, isFestival, festivalName);
            }
        } catch (IOException | InterruptedException e) {
            System.out.println("[XGBoostPredictor] ML service unavailable. Using fallback.");
        }
        return FallbackPredictor.predictHeuristic(dateTime, festivalCalendar);
    }

    @Override
    public String getPredictorName() {
        return "XGBoost Feature-Based Classifier";
    }
}
