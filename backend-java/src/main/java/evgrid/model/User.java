package evgrid.model;

import java.util.ArrayList;
import java.util.List;

/**
 * ENCAPSULATION: User encapsulates all user-related data.
 * GreenPoints, charging history, and vehicle are private.
 * The user can earn points but not directly set them (controlled access).
 */
public class User {

    private String userId;
    private String name;
    private String email;
    private int greenPoints;                      // Eco reward points
    private double totalCO2SavedKg;              // Total CO2 offset
    private double totalKWhConsumedFromGrid;     // Total energy used
    private EVVehicle vehicle;                   // The user's EV
    private List<ChargingSession> chargingHistory; // All past sessions

    public User(String userId, String name, String email, EVVehicle vehicle) {
        this.userId            = userId;
        this.name              = name;
        this.email             = email;
        this.vehicle           = vehicle;
        this.greenPoints       = 0;
        this.totalCO2SavedKg   = 0.0;
        this.totalKWhConsumedFromGrid = 0.0;
        this.chargingHistory   = new ArrayList<>();
    }

    // --- Business Logic ---

    /**
     * Award green points to user. Points cannot go negative.
     * @param points points to add (positive) or deduct (negative)
     */
    public void awardGreenPoints(int points) {
        this.greenPoints = Math.max(0, this.greenPoints + points);
    }

    /**
     * Record a completed charging session for this user.
     * Also updates CO2 saved and energy consumed counters.
     * @param session the completed charging session
     */
    public void recordSession(ChargingSession session) {
        chargingHistory.add(session);
        totalCO2SavedKg          += session.getCo2SavedKg();
        totalKWhConsumedFromGrid  += session.getKwhConsumed();
    }

    /**
     * Get the user's tier based on green points.
     * @return tier name: "Bronze", "Silver", "Gold", "Platinum"
     */
    public String getTier() {
        if (greenPoints < 100)  return "🥉 Bronze";
        if (greenPoints < 500)  return "🥈 Silver";
        if (greenPoints < 1500) return "🥇 Gold";
        return "💎 Platinum";
    }

    // --- Getters (Encapsulation) ---
    public String getUserId()                          { return userId; }
    public String getName()                            { return name; }
    public String getEmail()                           { return email; }
    public int getGreenPoints()                        { return greenPoints; }
    public double getTotalCO2SavedKg()                { return totalCO2SavedKg; }
    public double getTotalKWhConsumedFromGrid()        { return totalKWhConsumedFromGrid; }
    public EVVehicle getVehicle()                      { return vehicle; }
    public List<ChargingSession> getChargingHistory()  { return new ArrayList<>(chargingHistory); } // defensive copy

    // --- Setters ---
    public void setVehicle(EVVehicle vehicle)          { this.vehicle = vehicle; }
    public void setName(String name)                   { this.name = name; }

    @Override
    public String toString() {
        return String.format("User{%s (%s) | Tier: %s | Points: %d | CO2 Saved: %.1f kg}",
                name, email, getTier(), greenPoints, totalCO2SavedKg);
    }
}
