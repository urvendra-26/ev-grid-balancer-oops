package evgrid.service;

import evgrid.interfaces.Notifier;
import evgrid.model.GridLoad;
import evgrid.model.LoadLevel;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * POLYMORPHISM + INTERFACE IMPLEMENTATION:
 * GridStressMonitor implements Notifier to issue grid stress alerts.
 * When grid load crosses critical thresholds, alerts are generated.
 *
 * OOP Concept: Implements Notifier interface, demonstrating how the
 * monitoring concern (watching load) and notification concern (alerting)
 * are separated — Single Responsibility Principle.
 */
public class GridStressMonitor implements Notifier {

    private final List<String> alertLog;  // In-memory alert history
    private boolean active;

    // Thresholds for grid stress levels
    private static final double STRESS_THRESHOLD   = 70.0;  // HIGH load
    private static final double CRITICAL_THRESHOLD = 88.0;  // Critical

    public GridStressMonitor() {
        this.alertLog = new ArrayList<>();
        this.active   = true;
    }

    /**
     * Analyze the current grid load and return alert information.
     * @param currentLoad the current grid load reading
     * @return GridAlert with level and message, or null if load is normal
     */
    public GridAlert analyzeLoad(GridLoad currentLoad) {
        double loadPercent = currentLoad.getLoadPercent();
        LoadLevel level    = currentLoad.getLevel();

        if (loadPercent >= CRITICAL_THRESHOLD) {
            String msg = String.format(
                "🔴 CRITICAL GRID STRESS! Load: %.1f%%. " +
                "Stop all EV charging immediately. Possible rolling blackout risk.",
                loadPercent);
            sendAlert("CRITICAL", msg);
            return new GridAlert("CRITICAL", msg, loadPercent, currentLoad.getTimestamp());

        } else if (loadPercent >= STRESS_THRESHOLD) {
            String msg = String.format(
                "🟠 HIGH GRID LOAD! Load: %.1f%%. " +
                "Please delay EV charging or switch to slow charging mode.",
                loadPercent);
            sendAlert("HIGH", msg);
            return new GridAlert("HIGH", msg, loadPercent, currentLoad.getTimestamp());

        } else if (level == LoadLevel.LOW) {
            String msg = String.format(
                "🟢 GRID IS FREE! Load only %.1f%%. " +
                "Best time to charge your EV at full speed — earn 50 bonus Green Points!",
                loadPercent);
            return new GridAlert("LOW", msg, loadPercent, currentLoad.getTimestamp());

        } else {
            String msg = String.format("🟡 MEDIUM LOAD (%.1f%%). Consider slow charging.", loadPercent);
            return new GridAlert("MEDIUM", msg, loadPercent, currentLoad.getTimestamp());
        }
    }

    // --- Notifier interface implementation ---
    @Override
    public void sendAlert(String alertLevel, String message) {
        String logEntry = String.format("[%s] %s: %s",
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
                alertLevel, message);
        alertLog.add(logEntry);
        System.out.println("ALERT >> " + logEntry);
    }

    @Override
    public boolean isActive() { return active; }

    // Getters
    public List<String> getAlertLog() { return new ArrayList<>(alertLog); }
    public void deactivate()          { this.active = false; }

    /**
     * Nested static class: GridAlert encapsulates a single alert event.
     * Demonstrates inner class usage in Java OOP.
     */
    public static class GridAlert {
        public final String level;
        public final String message;
        public final double loadPercent;
        public final LocalDateTime timestamp;

        public GridAlert(String level, String message, double loadPercent, LocalDateTime timestamp) {
            this.level       = level;
            this.message     = message;
            this.loadPercent = loadPercent;
            this.timestamp   = timestamp;
        }
    }
}
