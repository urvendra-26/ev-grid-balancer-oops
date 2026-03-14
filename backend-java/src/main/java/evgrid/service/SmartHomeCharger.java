package evgrid.service;

import evgrid.interfaces.ChargingStrategy;
import evgrid.model.GridLoad;
import evgrid.model.LoadLevel;

/**
 * INHERITANCE BASE CLASS:
 * SmartHomeCharger is the base class for all home charging strategies.
 * It provides a default "adaptive" charging behavior based on grid load.
 * FastCharger and SlowCharger EXTEND this class to override specific behavior.
 *
 * OOP: This demonstrates INHERITANCE — subclasses inherit common logic
 * (max rate configuration, strategy description utilities) and override
 * the core getChargingRate() method with specialized behavior.
 */
public class SmartHomeCharger implements ChargingStrategy {

    // Protected so subclasses can access them
    protected final double maxRateKW;     // Maximum charging rate this charger supports
    protected final String chargerName;   // Human-readable name

    // Rate multipliers per load level
    protected static final double HIGH_LOAD_MULTIPLIER   = 0.20; // 20% of max rate
    protected static final double MEDIUM_LOAD_MULTIPLIER = 0.60; // 60% of max rate
    protected static final double LOW_LOAD_MULTIPLIER    = 1.00; // 100% (full speed)

    public SmartHomeCharger(double maxRateKW, String chargerName) {
        this.maxRateKW    = maxRateKW;
        this.chargerName  = chargerName;
    }

    /**
     * Default smart charging: reduce rate based on grid load.
     * HIGH   load → 20% rate (minimal draw on stressed grid)
     * MEDIUM load → 60% rate (balanced)
     * LOW    load → 100% rate (charge at full speed, help grid utilization)
     *
     * Subclasses can OVERRIDE this for different behavior (Polymorphism).
     */
    @Override
    public double getChargingRate(GridLoad currentLoad) {
        LoadLevel level = currentLoad.getLevel();
        return switch (level) {
            case HIGH   -> maxRateKW * HIGH_LOAD_MULTIPLIER;
            case MEDIUM -> maxRateKW * MEDIUM_LOAD_MULTIPLIER;
            case LOW    -> maxRateKW * LOW_LOAD_MULTIPLIER;
        };
    }

    @Override
    public String getStrategyDescription() {
        return String.format("[%s] Adaptive smart charging up to %.1f kW", chargerName, maxRateKW);
    }

    // Getter
    public double getMaxRateKW()   { return maxRateKW; }
    public String getChargerName() { return chargerName; }
}
