package evgrid.service;

import evgrid.model.GridLoad;

/**
 * CO2Estimator calculates the environmental benefit of EV charging
 * compared to a petrol vehicle, and estimates grid emission intensity.
 *
 * OOP Concept: Demonstrates Encapsulation — emission constants are
 * private, and public methods provide only the derived outputs.
 * Also demonstrates STATIC FACTORY METHODS for common calculations.
 */
public class CO2Estimator {

    // Private constants — Indian grid emission factors
    // Source: Ministry of Power, India (2023 average)
    private static final double GRID_CO2_KG_PER_KWH     = 0.82;  // kg CO2 per kWh from grid
    private static final double PETROL_CO2_KG_PER_LITRE  = 2.31;  // kg CO2 per litre petrol
    private static final double PETROL_CAR_KM_PER_LITRE  = 15.0;  // avg petrol car mileage
    private static final double EV_KM_PER_KWH             = 6.0;   // avg EV efficiency

    // CO2 per km for petrol car
    private static final double PETROL_CO2_PER_KM =
            PETROL_CO2_KG_PER_LITRE / PETROL_CAR_KM_PER_LITRE; // ≈ 0.154 kg/km

    // CO2 per km for EV (grid-charged)
    private static final double EV_CO2_PER_KM =
            GRID_CO2_KG_PER_KWH / EV_KM_PER_KWH; // ≈ 0.137 kg/km

    // CO2 SAVED per km (EV vs petrol)
    private static final double CO2_SAVED_PER_KM = PETROL_CO2_PER_KM - EV_CO2_PER_KM; // ≈ 0.017 kg/km

    /**
     * Calculate CO2 saved by driving X km in an EV vs a petrol car.
     * @param distanceKm km driven in EV
     * @return CO2 saved in kg
     */
    public static double calculateCO2SavedKg(double distanceKm) {
        return distanceKm * CO2_SAVED_PER_KM;
    }

    /**
     * Calculate CO2 emission from charging a given amount of energy.
     * @param kwhCharged kWh drawn from grid
     * @return CO2 emitted in kg
     */
    public static double calculateChargingCO2Kg(double kwhCharged) {
        return kwhCharged * GRID_CO2_KG_PER_KWH;
    }

    /**
     * Total net CO2 saved: EV saves emissions per km, but charging emits some.
     * Net = CO2 saved by not burning petrol - CO2 from charging.
     * @param distanceKm km driven
     * @param kwhCharged kWh charged for that trip
     * @return net CO2 saved in kg (positive = EV is greener)
     */
    public static double calculateNetCO2SavedKg(double distanceKm, double kwhCharged) {
        double co2AvoidedByNotUsingPetrol = distanceKm * PETROL_CO2_PER_KM;
        double co2FromCharging = kwhCharged * GRID_CO2_KG_PER_KWH;
        return co2AvoidedByNotUsingPetrol - co2FromCharging;
    }

    /**
     * Convert CO2 saved into equivalent trees planted (approx 21 kg CO2/tree/year).
     * @param co2Kg CO2 saved in kg
     * @return equivalent tree-years
     */
    public static double toEquivalentTrees(double co2Kg) {
        return co2Kg / 21.0;
    }

    /**
     * Get the current grid's "green rating" based on load.
     * High load often means more fossil fuel generation is online.
     * @param currentLoad current grid load reading
     * @return emission factor in kg CO2/kWh (higher when grid is stressed)
     */
    public static double getEffectiveEmissionFactor(GridLoad currentLoad) {
        double loadPercent = currentLoad.getLoadPercent();
        // When load is high, coal plants are online → higher emissions
        if (loadPercent > 70) return GRID_CO2_KG_PER_KWH * 1.25; // peak coal generation
        if (loadPercent > 40) return GRID_CO2_KG_PER_KWH * 1.05; // mixed generation
        return GRID_CO2_KG_PER_KWH * 0.80; // solar/wind often available at night
    }

    /**
     * Get a human-readable CO2 summary.
     * @param totalCO2SavedKg cumulative CO2 saved
     * @return formatted string
     */
    public static String getSummary(double totalCO2SavedKg) {
        double trees = toEquivalentTrees(totalCO2SavedKg);
        return String.format("🌱 You've saved %.2f kg CO2 (= %.1f trees planted equivalent)", 
                             totalCO2SavedKg, trees);
    }
}
