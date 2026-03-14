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
 * POLYMORPHISM + INHERITANCE:
 * ProphetPredictor implements the Predictor interface.
 * It calls the Python ML Flask service running Prophet time-series model.
 *
 * OOP Concept: This class represents a CONCRETE implementation of the abstract
 * Predictor contract. You can swap it with XGBoostPredictor without changing
 * any calling code — that's Polymorphism in action.
 */
public class ProphetPredictor implements Predictor {

    private final String mlServiceUrl;
    private final FestivalCalendar festivalCalendar;
    private final HttpClient httpClient;

    public ProphetPredictor(String mlServiceUrl, FestivalCalendar festivalCalendar) {
        this.mlServiceUrl    = mlServiceUrl;
        this.festivalCalendar = festivalCalendar;
        this.httpClient      = HttpClient.newHttpClient();
    }

    /**
     * Predict grid load using the Prophet model via Python Flask API.
     * Falls back to heuristic model if Python service is unavailable.
     * @param dateTime target datetime for prediction
     * @return GridLoad with predicted values
     */
    @Override
    public GridLoad predict(LocalDateTime dateTime) {
        try {
            String isoTime = dateTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            String url = mlServiceUrl + "/predict?datetime=" + isoTime + "&model=prophet";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .timeout(java.time.Duration.ofSeconds(10))
                    .build();

            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
                double loadKW = json.get("load_kw").getAsDouble();
                double capacityKW = json.has("capacity_kw") ? json.get("capacity_kw").getAsDouble() : 15000.0;

                boolean isFestival = festivalCalendar.isFestival(dateTime.toLocalDate());
                String festivalName = festivalCalendar.getFestivalName(dateTime.toLocalDate());

                return new GridLoad(dateTime, loadKW, capacityKW, isFestival, festivalName);
            }
        } catch (IOException | InterruptedException e) {
            System.out.println("[ProphetPredictor] ML service unavailable. Using heuristic fallback.");
        }
        // Fallback: heuristic-based prediction
        return FallbackPredictor.predictHeuristic(dateTime, festivalCalendar);
    }

    @Override
    public String getPredictorName() {
        return "Prophet Time-Series Forecaster";
    }
}
