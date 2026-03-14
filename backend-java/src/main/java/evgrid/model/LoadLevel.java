package evgrid.model;

/**
 * ENCAPSULATION: LoadLevel enum represents possible grid load states.
 * Groups related constants and provides behavior via methods.
 */
public enum LoadLevel {
    LOW("Low", "🟢", "Safe to charge at full speed!", 0, 40),
    MEDIUM("Medium", "🟡", "Consider delaying charging or use slow charge.", 40, 70),
    HIGH("High", "🔴", "Avoid charging! Grid is under heavy load.", 70, 100);

    // Private fields — encapsulated inside enum
    private final String displayName;
    private final String emoji;
    private final String advice;
    private final int minPercent;
    private final int maxPercent;

    LoadLevel(String displayName, String emoji, String advice, int minPercent, int maxPercent) {
        this.displayName = displayName;
        this.emoji = emoji;
        this.advice = advice;
        this.minPercent = minPercent;
        this.maxPercent = maxPercent;
    }

    // --- Getters (Encapsulation) ---
    public String getDisplayName() { return displayName; }
    public String getEmoji()       { return emoji; }
    public String getAdvice()      { return advice; }
    public int getMinPercent()     { return minPercent; }
    public int getMaxPercent()     { return maxPercent; }

    /**
     * Classify a load percentage value into a LoadLevel.
     * @param loadPercent load as percentage of grid capacity (0-100)
     * @return corresponding LoadLevel
     */
    public static LoadLevel classify(double loadPercent) {
        if (loadPercent < 40) return LOW;
        if (loadPercent < 70) return MEDIUM;
        return HIGH;
    }

    @Override
    public String toString() {
        return emoji + " " + displayName;
    }
}
