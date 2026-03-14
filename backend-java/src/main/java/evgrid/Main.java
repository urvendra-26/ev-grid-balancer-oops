package evgrid;

import evgrid.controller.GridController;
import evgrid.model.ChargingStation;
import evgrid.model.FestivalCalendar;
import evgrid.service.*;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static spark.Spark.*;

/**
 * Main entry point for the EV Grid Balancer Java backend.
 *
 * This class ASSEMBLES all the OOP components:
 *   - Creates the FestivalCalendar
 *   - Creates Predictor implementations (Prophet, XGBoost, Ensemble)
 *   - Creates charging strategies (SmartHome, Fast, Slow chargers)
 *   - Wires everything through Dependency Injection
 *   - Starts the Spark Java HTTP server
 *
 * OOP Concept: This is the COMPOSITION ROOT —
 * where all objects are constructed and wired together.
 */
public class Main {

    private static final int PORT = 4567;
    private static final String ML_SERVICE_URL = "http://localhost:5000";

    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════════════════╗");
        System.out.println("║     ⚡ EV Grid Balancer — Java OOP Project    ║");
        System.out.println("║        Powering Smart EV Charging in India    ║");
        System.out.println("╚══════════════════════════════════════════════╝");

        // ── Step 1: Create foundational objects ──────────────────────────────
        int currentYear = LocalDateTime.now().getYear();
        FestivalCalendar festivalCalendar = new FestivalCalendar(currentYear);
        System.out.println("✅ Festival calendar loaded for year " + currentYear);

        // ── Step 2: Create Predictor implementations (POLYMORPHISM demo) ────
        // All three implement the Predictor interface
        ProphetPredictor prophetPredictor     = new ProphetPredictor(ML_SERVICE_URL, festivalCalendar);
        XGBoostPredictor xgboostPredictor     = new XGBoostPredictor(ML_SERVICE_URL, festivalCalendar);

        // Ensemble uses BOTH predictors (Composition + Polymorphism)
        EnsemblePredictor ensemblePredictor   = new EnsemblePredictor(
                Arrays.asList(prophetPredictor, xgboostPredictor),
                festivalCalendar
        );
        System.out.println("✅ Predictors initialized: " + ensemblePredictor.getPredictorName());

        // ── Step 3: Create Charging Strategies (INHERITANCE demo) ───────────
        SmartHomeCharger smartCharger = new SmartHomeCharger(7.4, "Standard Smart Charger");
        FastCharger fastCharger       = new FastCharger(22.0);  // extends SmartHomeCharger
        SlowCharger slowCharger       = new SlowCharger(3.3);   // extends SmartHomeCharger
        System.out.println("✅ Charging strategies loaded: Smart / Fast / Slow");

        // POLYMORPHISM demo in console: all three respond to same message
        System.out.println("\n📌 OOP POLYMORPHISM DEMO (same getCurrentLoad for all chargers):");
        evgrid.model.GridLoad demoLoad = FallbackPredictor.predictHeuristic(LocalDateTime.now(), festivalCalendar);
        System.out.println("   Current Load: " + demoLoad.getSummary());
        // Calling the SAME method on different objects → different behavior
        System.out.printf("   SmartCharger rate: %.2f kW%n", smartCharger.getChargingRate(demoLoad));
        System.out.printf("   FastCharger  rate: %.2f kW%n", fastCharger.getChargingRate(demoLoad));
        System.out.printf("   SlowCharger  rate: %.2f kW%n", slowCharger.getChargingRate(demoLoad));

        // ── Step 4: Create Service objects ───────────────────────────────────
        ChargingWindowOptimizer windowOptimizer = new ChargingWindowOptimizer(ensemblePredictor);
        RecommendationEngine engine             = new RecommendationEngine(
                ensemblePredictor, windowOptimizer, festivalCalendar);
        GridStressMonitor monitor               = new GridStressMonitor();
        List<ChargingStation> stations          = DataSeeder.getSampleStations();
        EVRangePlanner rangePlanner             = new EVRangePlanner(stations);

        System.out.println("\n✅ All services initialized.");
        System.out.println("   → " + stations.size() + " charging stations loaded across India");

        // ── Step 5: Demonstrate Recommendation ──────────────────────────────
        System.out.println("\n📌 SAMPLE RECOMMENDATION:");
        evgrid.model.ChargingRecommendation rec = engine.recommend(smartCharger);
        System.out.println("   " + rec.getAdvice());
        System.out.printf("   Charge Rate: %.2f kW | Window: %s | Green Bonus: +%d pts%n",
                rec.getRecommendedChargingRateKW(),
                rec.getNextOptimalWindow(),
                rec.getEstimatedGreenPointsBonus());

        // ── Step 6: Start HTTP Server ────────────────────────────────────────
        port(PORT);
        staticFiles.location("/public"); // Serve frontend if bundled

        new GridController(engine, monitor, rangePlanner, windowOptimizer,
                           festivalCalendar, stations);

        System.out.println("\n🚀 Server started at http://localhost:" + PORT);
        System.out.println("   API Docs:");
        System.out.println("   GET  http://localhost:" + PORT + "/api/grid/current");
        System.out.println("   GET  http://localhost:" + PORT + "/api/grid/forecast?hours=24");
        System.out.println("   GET  http://localhost:" + PORT + "/api/recommendation");
        System.out.println("   GET  http://localhost:" + PORT + "/api/stations");
        System.out.println("   POST http://localhost:" + PORT + "/api/range");
        System.out.println("   GET  http://localhost:" + PORT + "/api/user/U001");
        System.out.println("   GET  http://localhost:" + PORT + "/api/heatmap");
        System.out.println("   GET  http://localhost:" + PORT + "/api/co2");
        System.out.println("   GET  http://localhost:" + PORT + "/api/health\n");
    }
}
