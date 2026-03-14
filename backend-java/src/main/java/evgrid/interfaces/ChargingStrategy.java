package evgrid.interfaces;

import evgrid.model.GridLoad;

/**
 * ABSTRACTION: ChargingStrategy interface defines a contract for all charging modes.
 * Smart Home Charger, Fast Charger, and Slow Charger each implement this interface.
 * The client code only needs to call getChargingRate() — it doesn't care HOW each
 * strategy calculates it. This is the Strategy Design Pattern.
 */
public interface ChargingStrategy {

    /**
     * Determine the charging rate in kW based on current grid load.
     * @param currentLoad the current GridLoad with level (LOW/MEDIUM/HIGH)
     * @return charging rate in kilowatts (kW)
     */
    double getChargingRate(GridLoad currentLoad);

    /**
     * Get a human-readable description of this charging strategy.
     * @return description string
     */
    String getStrategyDescription();
}
