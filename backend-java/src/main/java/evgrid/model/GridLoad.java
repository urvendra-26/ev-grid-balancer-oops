package evgrid.model;

import java.time.LocalDateTime;

/**
 * ENCAPSULATION: GridLoad encapsulates all data about a grid load reading.
 * All fields are private; access is only through public getters/setters.
 * This prevents external code from directly modifying the internal state.
 */
public class GridLoad {

    // Private fields — cannot be accessed directly outside this class
    private LocalDateTime timestamp;
    private double loadKW;          // Load in kilowatts
    private double maxCapacityKW;  // Maximum grid capacity in kW
    private LoadLevel level;        // Classified load level
    private double loadPercent;    // Load as percentage of capacity
    private boolean isFestivalDay; // Is today a festival?
    private String festivalName;   // Festival name if applicable

    // Constructor
    public GridLoad(LocalDateTime timestamp, double loadKW, double maxCapacityKW) {
        this.timestamp     = timestamp;
        this.loadKW        = loadKW;
        this.maxCapacityKW = maxCapacityKW;
        this.loadPercent   = (loadKW / maxCapacityKW) * 100.0;
        this.level         = LoadLevel.classify(this.loadPercent);
        this.isFestivalDay = false;
        this.festivalName  = "";
    }

    // Constructor with festival info
    public GridLoad(LocalDateTime timestamp, double loadKW, double maxCapacityKW,
                    boolean isFestivalDay, String festivalName) {
        this(timestamp, loadKW, maxCapacityKW);
        this.isFestivalDay = isFestivalDay;
        this.festivalName  = festivalName;
        // Recalculate level with festival boost
        if (isFestivalDay) {
            this.loadPercent = Math.min(100, this.loadPercent * 1.15); // 15% extra during festivals
            this.level = LoadLevel.classify(this.loadPercent);
        }
    }

    // --- Getters (Encapsulation — read-only access to private fields) ---
    public LocalDateTime getTimestamp()    { return timestamp; }
    public double getLoadKW()              { return loadKW; }
    public double getMaxCapacityKW()       { return maxCapacityKW; }
    public LoadLevel getLevel()            { return level; }
    public double getLoadPercent()         { return loadPercent; }
    public boolean isFestivalDay()         { return isFestivalDay; }
    public String getFestivalName()        { return festivalName; }

    // --- Setters (Controlled mutation) ---
    public void setFestivalInfo(boolean isFestivalDay, String festivalName) {
        this.isFestivalDay = isFestivalDay;
        this.festivalName  = festivalName;
    }

    /**
     * Returns a friendly summary of the current grid load.
     */
    public String getSummary() {
        String base = String.format("Grid Load: %.1f kW (%.1f%%) — %s", loadKW, loadPercent, level);
        if (isFestivalDay && !festivalName.isEmpty()) {
            base += " | 🎉 Festival: " + festivalName + " (load elevated)";
        }
        return base;
    }

    @Override
    public String toString() {
        return "GridLoad{" +
                "timestamp=" + timestamp +
                ", loadKW=" + loadKW +
                ", loadPercent=" + String.format("%.1f", loadPercent) + "%" +
                ", level=" + level +
                ", festival=" + (isFestivalDay ? festivalName : "none") +
                '}';
    }
}
