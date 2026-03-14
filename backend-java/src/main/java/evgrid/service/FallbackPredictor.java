package evgrid.service;

import evgrid.model.FestivalCalendar;
import evgrid.model.GridLoad;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.Random;

/**
 * FallbackPredictor provides heuristic-based load prediction when the
 * Python ML service is offline. It uses hand-crafted rules covering:
 *   - Hour-of-day patterns (morning/evening peaks)
 *   - Day-of-week patterns (weekend vs weekday)
 *   - Seasonal patterns (summer AC surge)
 *   - Festival spikes
 *
 * NOTE: This is NOT implementing Predictor interface — it is a utility class
 * used internally by ProphetPredictor and XGBoostPredictor.
 */
public class FallbackPredictor {

    private static final double MAX_CAPACITY_KW = 15000.0;
    private static final Random NOISE = new Random(42);

    /**
     * Predict grid load using heuristic rules.
     * @param dt              target datetime
     * @param festivalCalendar calendar for festival lookup
     * @return GridLoad prediction
     */
    public static GridLoad predictHeuristic(LocalDateTime dt, FestivalCalendar festivalCalendar) {
        int hour = dt.getHour();
        DayOfWeek dow = dt.getDayOfWeek();
        Month month = dt.getMonth();
        LocalDate date = dt.toLocalDate();

        // Base load: 40% of capacity
        double loadPercent = 40.0;

        // Hour-of-day pattern (Indian load curve)
        loadPercent += getHourlyPattern(hour);

        // Day-of-week pattern
        if (dow == DayOfWeek.SUNDAY || dow == DayOfWeek.SATURDAY) {
            loadPercent += 5.0; // Weekends: people at home, more AC/appliances
        } else {
            loadPercent += 8.0; // Weekdays: office + industrial load
        }

        // Seasonal pattern (India)
        loadPercent += getSeasonalBoost(month);

        // Festival boost
        boolean isFestival = festivalCalendar.isFestival(date);
        String festivalName = "";
        if (isFestival) {
            festivalName = festivalCalendar.getFestivalName(date);
            double multiplier = festivalCalendar.getLoadMultiplier(festivalName);
            loadPercent *= multiplier;
        }

        // Add realistic noise (±3%)
        loadPercent += (NOISE.nextDouble() - 0.5) * 6.0;
        loadPercent = Math.max(15.0, Math.min(95.0, loadPercent));

        double loadKW = (loadPercent / 100.0) * MAX_CAPACITY_KW;
        return new GridLoad(dt, loadKW, MAX_CAPACITY_KW, isFestival, festivalName);
    }

    /**
     * Indian hourly load profile: two peaks (morning 9-11 AM, evening 7-11 PM)
     */
    private static double getHourlyPattern(int hour) {
        return switch (hour) {
            case 0, 1, 2, 3 -> -18.0;  // Deep night — low load
            case 4, 5       -> -15.0;  // Pre-dawn
            case 6, 7       -> -5.0;   // Early morning ramp-up
            case 8, 9       ->  8.0;   // Morning peak start
            case 10, 11     -> 12.0;   // Morning peak
            case 12, 13     ->  8.0;   // Midday dip
            case 14, 15     ->  5.0;   // Early afternoon
            case 16         ->  3.0;   // Pre-evening
            case 17, 18     -> 10.0;   // Evening climb
            case 19, 20, 21 -> 18.0;   // Evening PEAK (lights, cooking, AC)
            case 22         -> 10.0;   // Late evening
            case 23         ->  0.0;   // Night
            default         ->  0.0;
        };
    }

    /**
     * Seasonal load adjustment for India.
     * Summer (Mar-Jun): highest due to AC.
     * Monsoon (Jul-Sep): moderate.
     * Winter (Nov-Feb): lower.
     */
    private static double getSeasonalBoost(Month month) {
        return switch (month) {
            case MARCH, APRIL   -> 10.0; // Pre-summer
            case MAY, JUNE      -> 18.0; // Peak summer (AC surge)
            case JULY, AUGUST   ->  5.0; // Monsoon
            case SEPTEMBER      ->  8.0; // Post-monsoon
            case OCTOBER        ->  5.0; // Autumn + Diwali season
            case NOVEMBER       ->  2.0; // Early winter
            case DECEMBER       ->  0.0; // Christmas
            case JANUARY        -> -2.0; // Cold winter
            case FEBRUARY       ->  0.0; // Late winter
            default             ->  0.0;
        };
    }
}
