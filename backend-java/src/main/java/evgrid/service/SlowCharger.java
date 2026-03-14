package evgrid.service;

import evgrid.model.GridLoad;
import evgrid.model.LoadLevel;

/**
 * INHERITANCE:
 * SlowCharger EXTENDS SmartHomeCharger.
 * It OVERRIDES getChargingRate() to be CONSERVATIVE — always charges slowly,
 * making it ideal for overnight charging where priority is grid stability.
 *
 * Represents a standard 3.3 kW home wall socket or basic charger.
 */
public class SlowCharger extends SmartHomeCharger {

    public SlowCharger(double maxRateKW) {
        super(maxRateKW, "Slow Charger");
    }

    /**
     * OVERRIDE: SlowCharger is very conservative.
     * HIGH load   → 10% (minimal draw, nearly paused)
     * MEDIUM load → 40% (moderate, gentle trickle)
     * LOW load    → 100% (charges at max, but max is already slow)
     */
    @Override
    public double getChargingRate(GridLoad currentLoad) {
        LoadLevel level = currentLoad.getLevel();
        return switch (level) {
            case HIGH   -> maxRateKW * 0.10; // Almost paused
            case MEDIUM -> maxRateKW * 0.40; // Gentle trickle
            case LOW    -> maxRateKW * 1.00; // Full rate (already slow)
        };
    }

    @Override
    public String getStrategyDescription() {
        return String.format("[Slow Charger] Conservative %.1f kW — Best for overnight/eco mode", maxRateKW);
    }
}
