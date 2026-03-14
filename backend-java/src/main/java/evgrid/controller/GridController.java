package evgrid.controller;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import evgrid.model.*;
import evgrid.service.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

import static spark.Spark.*;

/**
 * GridController is the REST API layer.
 * It exposes all Java backend functionality as JSON endpoints
 * consumed by the web dashboard frontend.
 *
 * OOP Concept: Controller pattern — separates HTTP routing concerns
 * from business logic (which lives in Service classes).
 * Uses COMPOSITION: holds references to service objects.
 */
public class GridController {

    private final RecommendationEngine engine;
    private final GridStressMonitor monitor;
    private final EVRangePlanner rangePlanner;
    private final ChargingWindowOptimizer windowOptimizer;
    private final FestivalCalendar festivalCalendar;
    private final List<ChargingStation> stations;
    private final Map<String, User> users;
    private final Gson gson;

    public GridController(RecommendationEngine engine,
                          GridStressMonitor monitor,
                          EVRangePlanner rangePlanner,
                          ChargingWindowOptimizer windowOptimizer,
                          FestivalCalendar festivalCalendar,
                          List<ChargingStation> stations) {
        this.engine           = engine;
        this.monitor          = monitor;
        this.rangePlanner     = rangePlanner;
        this.windowOptimizer  = windowOptimizer;
        this.festivalCalendar = festivalCalendar;
        this.stations         = stations;
        this.users            = new HashMap<>();
        this.gson             = new GsonBuilder()
                .registerTypeAdapter(LocalDateTime.class, 
                    (com.google.gson.JsonSerializer<LocalDateTime>) (src, type, ctx) ->
                        ctx.serialize(src.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)))
                .setPrettyPrinting()
                .create();

        // Seed sample user
        User sampleUser = DataSeeder.getSampleUser();
        users.put(sampleUser.getUserId(), sampleUser);

        initRoutes();
    }

    private void initRoutes() {
        // CORS config for frontend
        options("/*", (req, res) -> {
            res.header("Access-Control-Allow-Headers", "Content-Type");
            res.header("Access-Control-Allow-Methods", "GET,POST,PUT,DELETE,OPTIONS");
            return "OK";
        });

        before((req, res) -> {
            res.header("Access-Control-Allow-Origin", "*");
            res.header("Content-Type", "application/json");
        });

        // ─── GET /api/health ─────────────────────────────────────────────────
        get("/api/health", (req, res) -> {
            Map<String, Object> health = new HashMap<>();
            health.put("status", "UP");
            health.put("service", "EV Grid Balancer API");
            health.put("timestamp", LocalDateTime.now().toString());
            return gson.toJson(health);
        });

        // ─── GET /api/grid/current ────────────────────────────────────────────
        // Returns current grid load, level, and alert
        get("/api/grid/current", (req, res) -> {
            LocalDateTime now = LocalDateTime.now();
            GridLoad load = FallbackPredictor.predictHeuristic(now, festivalCalendar);
            GridStressMonitor.GridAlert alert = monitor.analyzeLoad(load);

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("timestamp", now.toString());
            data.put("loadKW", Math.round(load.getLoadKW()));
            data.put("maxCapacityKW", load.getMaxCapacityKW());
            data.put("loadPercent", Math.round(load.getLoadPercent() * 10.0) / 10.0);
            data.put("level", load.getLevel().name());
            data.put("levelDisplay", load.getLevel().toString());
            data.put("isFestival", load.isFestivalDay());
            data.put("festivalName", load.getFestivalName());
            data.put("alertLevel", alert.level);
            data.put("alertMessage", alert.message);
            data.put("advice", load.getLevel().getAdvice());
            return gson.toJson(data);
        });

        // ─── GET /api/grid/forecast?hours=24 ─────────────────────────────────
        get("/api/grid/forecast", (req, res) -> {
            int hours = Integer.parseInt(req.queryParamOrDefault("hours", "24"));
            hours = Math.min(hours, 48);

            GridLoad[] forecast = engine.forecastNextHours(hours);
            List<Map<String, Object>> result = new ArrayList<>();

            for (GridLoad gl : forecast) {
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("timestamp", gl.getTimestamp().toString());
                entry.put("hour", gl.getTimestamp().getHour());
                entry.put("loadKW", Math.round(gl.getLoadKW()));
                entry.put("loadPercent", Math.round(gl.getLoadPercent() * 10.0) / 10.0);
                entry.put("level", gl.getLevel().name());
                entry.put("isFestival", gl.isFestivalDay());
                entry.put("festivalName", gl.getFestivalName());
                result.add(entry);
            }
            return gson.toJson(result);
        });

        // ─── GET /api/recommendation ─────────────────────────────────────────
        get("/api/recommendation", (req, res) -> {
            String chargerType = req.queryParamOrDefault("charger", "smart");
            SmartHomeCharger charger = switch (chargerType.toLowerCase()) {
                case "fast"  -> new FastCharger(22.0);
                case "slow"  -> new SlowCharger(3.3);
                default      -> new SmartHomeCharger(7.4, "Smart Home Charger");
            };

            ChargingRecommendation rec = engine.recommend(charger);

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("shouldChargeNow",           rec.isShouldChargeNow());
            data.put("advice",                    rec.getAdvice());
            data.put("currentLevel",              rec.getCurrentLevel().name());
            data.put("currentLoadPercent",        rec.getCurrentLoadPercent());
            data.put("recommendedRateKW",         rec.getRecommendedChargingRateKW());
            data.put("nextOptimalWindow",         rec.getNextOptimalWindow());
            data.put("estimatedGreenPointsBonus", rec.getEstimatedGreenPointsBonus());
            data.put("reason",                    rec.getReason());
            return gson.toJson(data);
        });

        // ─── GET /api/windows?date=2025-01-15&count=3 ─────────────────────────
        get("/api/windows", (req, res) -> {
            int count = Integer.parseInt(req.queryParamOrDefault("count", "3"));
            LocalDateTime date = LocalDateTime.now();

            List<ChargingWindowOptimizer.ChargingWindow> windows =
                    windowOptimizer.findOptimalWindows(date, count, 2);

            List<Map<String, Object>> result = new ArrayList<>();
            for (ChargingWindowOptimizer.ChargingWindow w : windows) {
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("startHour",       w.startHour);
                entry.put("endHour",         w.endHour);
                entry.put("timeRange",       w.getTimeRange());
                entry.put("avgLoadPercent",  Math.round(w.avgLoadPercent * 10.0) / 10.0);
                entry.put("level",           w.avgLevel.name());
                entry.put("greenPointsBonus", w.greenPointsBonus);
                result.add(entry);
            }
            return gson.toJson(result);
        });

        // ─── GET /api/stations?lat=28.63&lng=77.22&radius=50 ─────────────────
        get("/api/stations", (req, res) -> {
            double lat    = Double.parseDouble(req.queryParamOrDefault("lat", "28.6315"));
            double lng    = Double.parseDouble(req.queryParamOrDefault("lng", "77.2167"));
            double radius = Double.parseDouble(req.queryParamOrDefault("radius", "300"));

            List<Map<String, Object>> result = new ArrayList<>();
            for (ChargingStation s : stations) {
                if (!s.isOperational()) continue;
                double dist = s.distanceFrom(lat, lng);
                if (dist <= radius) {
                    Map<String, Object> entry = new LinkedHashMap<>();
                    entry.put("stationId",     s.getStationId());
                    entry.put("name",          s.getName());
                    entry.put("lat",           s.getLatitude());
                    entry.put("lng",           s.getLongitude());
                    entry.put("type",          s.getType());
                    entry.put("speedKW",       s.getChargingSpeedKW());
                    entry.put("availablePorts", s.getAvailablePorts());
                    entry.put("totalPorts",    s.getTotalPorts());
                    entry.put("pricePerKWh",   s.getPricePerKWh());
                    entry.put("address",       s.getAddress());
                    entry.put("distanceKm",    Math.round(dist * 10.0) / 10.0);
                    result.add(entry);
                }
            }
            // Sort by distance
            result.sort((a, b) -> Double.compare((Double)a.get("distanceKm"), (Double)b.get("distanceKm")));
            return gson.toJson(result);
        });

        // ─── POST /api/range ──────────────────────────────────────────────────
        // Body: {currentLat, currentLng, destLat, destLng, currentChargeKWh, batteryKWh}
        post("/api/range", (req, res) -> {
            com.google.gson.JsonObject body = com.google.gson.JsonParser.parseString(req.body()).getAsJsonObject();
            double currentLat       = body.get("currentLat").getAsDouble();
            double currentLng       = body.get("currentLng").getAsDouble();
            double destLat          = body.get("destLat").getAsDouble();
            double destLng          = body.get("destLng").getAsDouble();
            double currentChargeKWh = body.get("currentChargeKWh").getAsDouble();
            double batteryKWh       = body.get("batteryKWh").getAsDouble();
            double rangePerKWh      = body.has("rangePerKWh") ? body.get("rangePerKWh").getAsDouble() : 7.0;

            EVVehicle tempVehicle = new EVVehicle("TEMP", "User", "Vehicle",
                    batteryKWh, currentChargeKWh, rangePerKWh, 7.4);
            EVRangePlanner.TripPlan plan = rangePlanner.planTrip(
                    tempVehicle, currentLat, currentLng, destLat, destLng, 30.0);

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("canReach",            plan.canReach);
            data.put("distanceKm",          Math.round(plan.distanceKm * 10.0) / 10.0);
            data.put("currentRangeKm",      Math.round(plan.currentRangeKm * 10.0) / 10.0);
            data.put("remainingRangeKm",    Math.round(plan.remainingRangeKm * 10.0) / 10.0);
            data.put("message",             plan.message);
            data.put("nearbyStationsCount", plan.nearbyStations.size());
            data.put("nearbyStations",      plan.nearbyStations.stream().limit(5).map(s -> {
                Map<String, Object> sm = new LinkedHashMap<>();
                sm.put("name", s.getName());
                sm.put("lat",  s.getLatitude());
                sm.put("lng",  s.getLongitude());
                sm.put("type", s.getType());
                sm.put("availablePorts", s.getAvailablePorts());
                sm.put("distanceKm", Math.round(s.distanceFrom(destLat, destLng) * 10.0) / 10.0);
                return sm;
            }).collect(Collectors.toList()));
            data.put("enrouteStations", plan.enrouteStations.stream().limit(3).map(s -> {
                Map<String, Object> sm = new LinkedHashMap<>();
                sm.put("name", s.getName());
                sm.put("lat",  s.getLatitude());
                sm.put("lng",  s.getLongitude());
                sm.put("type", s.getType());
                return sm;
            }).collect(Collectors.toList()));
            return gson.toJson(data);
        });

        // ─── GET /api/user/:id ────────────────────────────────────────────────
        get("/api/user/:id", (req, res) -> {
            String id = req.params(":id");
            User user = users.getOrDefault(id, DataSeeder.getSampleUser());
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("userId",          user.getUserId());
            data.put("name",            user.getName());
            data.put("email",           user.getEmail());
            data.put("greenPoints",     user.getGreenPoints());
            data.put("tier",            user.getTier());
            data.put("totalCO2SavedKg", Math.round(user.getTotalCO2SavedKg() * 100.0) / 100.0);
            data.put("co2Summary",      CO2Estimator.getSummary(user.getTotalCO2SavedKg()));
            data.put("sessionsCount",   user.getChargingHistory().size());
            if (user.getVehicle() != null) {
                EVVehicle v = user.getVehicle();
                Map<String, Object> vMap = new LinkedHashMap<>();
                vMap.put("name",            v.getFullName());
                vMap.put("batteryKWh",      v.getBatteryCapacityKWh());
                vMap.put("currentChargeKWh", v.getCurrentChargeKWh());
                vMap.put("stateOfChargePct", Math.round(v.getStateOfChargePercent()));
                vMap.put("rangeKm",         Math.round(v.getCurrentRangeKm()));
                data.put("vehicle", vMap);
            }
            return gson.toJson(data);
        });

        // ─── GET /api/heatmap ─────────────────────────────────────────────────
        // Returns 7x24 grid of avg load percent (day × hour)
        get("/api/heatmap", (req, res) -> {
            // Generate a week of hourly predictions
            LocalDateTime base = LocalDateTime.now().withMinute(0).withSecond(0).withNano(0)
                                              .minusDays(3);
            List<Map<String, Object>> data = new ArrayList<>();
            String[] days = {"Mon","Tue","Wed","Thu","Fri","Sat","Sun"};
            for (int d = 0; d < 7; d++) {
                for (int h = 0; h < 24; h++) {
                    GridLoad gl = FallbackPredictor.predictHeuristic(base.plusDays(d).withHour(h), festivalCalendar);
                    Map<String, Object> cell = new LinkedHashMap<>();
                    cell.put("day",         days[d]);
                    cell.put("dayIndex",    d);
                    cell.put("hour",        h);
                    cell.put("loadPercent", Math.round(gl.getLoadPercent() * 10.0) / 10.0);
                    cell.put("level",       gl.getLevel().name());
                    data.add(cell);
                }
            }
            return gson.toJson(data);
        });

        // ─── GET /api/co2?userId=U001 ─────────────────────────────────────────
        get("/api/co2", (req, res) -> {
            String userId = req.queryParamOrDefault("userId", "U001");
            User user = users.getOrDefault(userId, DataSeeder.getSampleUser());
            double co2Saved = user.getTotalCO2SavedKg() + 12.5; // demo baseline

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("totalCO2SavedKg",     Math.round(co2Saved * 100.0) / 100.0);
            data.put("equivalentTrees",     Math.round(CO2Estimator.toEquivalentTrees(co2Saved) * 100.0) / 100.0);
            data.put("petrolLitresSaved",   Math.round(co2Saved / 2.31 * 100.0) / 100.0);
            data.put("summary",             CO2Estimator.getSummary(co2Saved));
            return gson.toJson(data);
        });

        // ─── GET /api/alerts ─────────────────────────────────────────────────
        get("/api/alerts", (req, res) -> {
            return gson.toJson(monitor.getAlertLog());
        });

        System.out.println("✅ All API routes registered!");
    }
}
