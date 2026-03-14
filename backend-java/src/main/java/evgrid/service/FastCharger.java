package evgrid.service;

import evgrid.model.GridLoad;
import evgrid.model.LoadLevel;

/**
 * INHERITANCE:
 * FastCharger EXTENDS SmartHomeCharger.
 * It OVERRIDES getChargingRate() to be MORE aggressive during LOW and MEDIUM load.
 * During HIGH load it still reduces rate (grid safety), but recovers faster.
 *
 * Represents a DC or high-power AC charger installed at home or commercial space.
 */
public class FastCharger extends SmartHomeCharger {

    private final double boostMultiplier; // Extra percentage during low load

    public FastCharger(double maxRateKW) {
        // Call parent constructor via super()
        super(maxRateKW, "Fast Charger");
        this.boostMultiplier = 1.0; // Always charges at max during LOW load
    }

    /**
     * OVERRIDE: FastCharger is more aggressive.
     * HIGH load   → 30% (slightly higher than base 20%)
     * MEDIUM load → 80% (higher than base 60%)
     * LOW load    → 100% (same — max rate)
     */
    @Override
    public double getChargingRate(GridLoad currentLoad) {
        LoadLevel level = currentLoad.getLevel();
        return switch (level) {
            case HIGH   -> maxRateKW * 0.30; // Still reduces for safety
            case MEDIUM -> maxRateKW * 0.80; // Higher than base class
            case LOW    -> maxRateKW * boostMultiplier; // Full speed
        };
    }

    @Override
    public String getStrategyDescription() {
        return String.format("[Fast Charger] High-power %.1f kW — Aggressive when grid is free", maxRateKW);
    }
}
