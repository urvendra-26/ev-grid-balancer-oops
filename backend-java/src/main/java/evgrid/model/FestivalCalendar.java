package evgrid.model;

import java.time.LocalDate;
import java.time.MonthDay;
import java.util.HashMap;
import java.util.Map;

/**
 * ENCAPSULATION: FestivalCalendar stores Indian festival dates and provides
 * lookup methods. Festivals cause grid load spikes due to lighting/AC usage.
 * Festival data is private and only accessible via query methods.
 */
public class FestivalCalendar {

    // Private festival data — key: MonthDay, value: Festival name
    private final Map<MonthDay, String> annualFestivals;

    // Variable festivals (approximate fixed dates for demonstration)
    private final Map<LocalDate, String> yearlyFestivals;

    public FestivalCalendar(int year) {
        annualFestivals = new HashMap<>();
        yearlyFestivals = new HashMap<>();
        loadFestivals(year);
    }

    /**
     * Load Indian festival dates. These cause elevated grid load.
     * For a production system, lunar calendar calculation would be used.
     */
    private void loadFestivals(int year) {
        // Fixed-date national holidays
        annualFestivals.put(MonthDay.of(1, 1),  "New Year");
        annualFestivals.put(MonthDay.of(1, 26), "Republic Day");
        annualFestivals.put(MonthDay.of(8, 15), "Independence Day");
        annualFestivals.put(MonthDay.of(10, 2), "Gandhi Jayanti");
        annualFestivals.put(MonthDay.of(12, 25),"Christmas");

        // Approximate variable festivals (simplified fixed dates for demo)
        yearlyFestivals.put(LocalDate.of(year, 3, 14),  "Holi");
        yearlyFestivals.put(LocalDate.of(year, 3, 13),  "Holika Dahan");
        yearlyFestivals.put(LocalDate.of(year, 10, 20), "Diwali");
        yearlyFestivals.put(LocalDate.of(year, 10, 19), "Chhoti Diwali");
        yearlyFestivals.put(LocalDate.of(year, 10, 18), "Dhanteras");
        yearlyFestivals.put(LocalDate.of(year, 10, 22), "Bhai Dooj");
        yearlyFestivals.put(LocalDate.of(year, 11, 1),  "Diwali Celebrations End");
        yearlyFestivals.put(LocalDate.of(year, 9, 7),   "Ganesh Chaturthi Start");
        yearlyFestivals.put(LocalDate.of(year, 9, 17),  "Ganesh Visarjan");
        yearlyFestivals.put(LocalDate.of(year, 4, 14),  "Baisakhi / Tamil New Year");
        yearlyFestivals.put(LocalDate.of(year, 3, 30),  "Eid-ul-Fitr");
        yearlyFestivals.put(LocalDate.of(year, 6, 7),   "Eid-ul-Adha");
        yearlyFestivals.put(LocalDate.of(year, 8, 26),  "Janmashtami");
        yearlyFestivals.put(LocalDate.of(year, 11, 15), "Guru Nanak Jayanti");
    }

    /**
     * Check if a given date is a festival day.
     * @param date date to check
     * @return true if it's a festival
     */
    public boolean isFestival(LocalDate date) {
        return annualFestivals.containsKey(MonthDay.from(date))
            || yearlyFestivals.containsKey(date);
    }

    /**
     * Get the festival name for a given date (empty string if not a festival).
     * @param date date to query
     * @return festival name or empty string
     */
    public String getFestivalName(LocalDate date) {
        String name = yearlyFestivals.get(date);
        if (name != null) return name;
        return annualFestivals.getOrDefault(MonthDay.from(date), "");
    }

    /**
     * Get estimated load multiplier for a festival day.
     * Diwali has highest load (lights, fireworks AC), Holi lower.
     * @param festivalName name of the festival
     * @return load multiplier (1.0 = normal, 1.3 = 30% higher)
     */
    public double getLoadMultiplier(String festivalName) {
        return switch (festivalName) {
            case "Diwali", "Chhoti Diwali" -> 1.35;
            case "Dhanteras", "Bhai Dooj"  -> 1.20;
            case "Holi", "Holika Dahan"     -> 1.15;
            case "New Year", "Christmas"    -> 1.25;
            case "Ganesh Chaturthi Start",
                 "Ganesh Visarjan"          -> 1.18;
            case "Eid-ul-Fitr","Eid-ul-Adha"-> 1.12;
            default                         -> 1.10;
        };
    }
}
