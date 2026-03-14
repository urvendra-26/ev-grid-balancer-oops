package evgrid.service;

import evgrid.model.ChargingStation;
import evgrid.model.EVVehicle;
import evgrid.model.User;

import java.util.ArrayList;
import java.util.List;

/**
 * DataSeeder provides pre-built sample data for demonstration purposes.
 * In a real system, this would be replaced by a database layer.
 *
 * OOP Concept: Factory pattern — static methods that create and return
 * fully initialized domain objects.
 */
public class DataSeeder {

    /**
     * Create sample EV models popular in India.
     */
    public static List<EVVehicle> getSampleVehicles() {
        List<EVVehicle> vehicles = new ArrayList<>();
        // vehicleId, brand, model, batteryCapacityKWh, currentChargeKWh, rangePerKWh, maxChargingRateKW
        vehicles.add(new EVVehicle("V001", "Tata",      "Nexon EV",       40.5, 28.0, 7.5, 7.2));
        vehicles.add(new EVVehicle("V002", "MG",        "ZS EV",          44.5, 32.0, 7.2, 7.4));
        vehicles.add(new EVVehicle("V003", "Hyundai",   "Kona Electric",  39.2, 25.0, 6.8, 11.0));
        vehicles.add(new EVVehicle("V004", "Tata",      "Tigor EV",       26.0, 18.0, 8.0, 3.3));
        vehicles.add(new EVVehicle("V005", "Kia",       "EV6",            77.4, 60.0, 6.5, 11.0));
        vehicles.add(new EVVehicle("V006", "BYD",       "Atto 3",         60.5, 45.0, 7.0, 11.0));
        vehicles.add(new EVVehicle("V007", "Mahindra",  "XUV400",         39.4, 22.0, 7.3, 7.2));
        vehicles.add(new EVVehicle("V008", "Ola",       "S1 Pro",          3.97, 2.5,100.0, 1.5)); // Scooter
        return vehicles;
    }

    /**
     * Create a sample user with a Tata Nexon EV.
     */
    public static User getSampleUser() {
        EVVehicle vehicle = new EVVehicle("V001", "Tata", "Nexon EV", 40.5, 28.0, 7.5, 7.2);
        User user = new User("U001", "Arjun Sharma", "arjun@example.com", vehicle);
        user.awardGreenPoints(250); // Some existing points
        return user;
    }

    /**
     * Create charging stations across major Indian cities.
     * Using real approximate coordinates for authenticity.
     */
    public static List<ChargingStation> getSampleStations() {
        List<ChargingStation> stations = new ArrayList<>();

        // Delhi NCR region
        stations.add(new ChargingStation("S001", "Tata Power - Connaught Place",
                28.6315, 77.2167, "AC_FAST", 4, 12.0, "Block C, Connaught Place, New Delhi"));
        stations.add(new ChargingStation("S002", "Fortum - Cyber Hub",
                28.4946, 77.0891, "DC_FAST", 2, 18.0, "Cyber Hub, DLF Cyber City, Gurugram"));
        stations.add(new ChargingStation("S003", "Ather Grid - Lajpat Nagar",
                28.5672, 77.2390, "AC_SLOW", 6, 8.0, "Central Market, Lajpat Nagar, Delhi"));
        stations.add(new ChargingStation("S004", "EESL - Noida Sector 62",
                28.6237, 77.3627, "AC_FAST", 4, 10.0, "Sector 62, Noida, Uttar Pradesh"));
        stations.add(new ChargingStation("S005", "ChargeZone - IGI Airport",
                28.5562, 77.1000, "DC_FAST", 6, 20.0, "Terminal 3, IGI Airport, New Delhi"));

        // Mumbai region
        stations.add(new ChargingStation("S006", "Tata Power - BKC",
                19.0665, 72.8682, "DC_FAST", 4, 18.0, "Bandra Kurla Complex, Mumbai"));
        stations.add(new ChargingStation("S007", "HPCL - Worli",
                19.0176, 72.8152, "AC_FAST", 3, 12.0, "Worli, Mumbai, Maharashtra"));
        stations.add(new ChargingStation("S008", "Kazam - Powai",
                19.1177, 72.9054, "AC_FAST", 4, 10.0, "Hiranandani Gardens, Powai, Mumbai"));

        // Bangalore
        stations.add(new ChargingStation("S009", "Fortum - Whitefield",
                12.9698, 77.7499, "DC_FAST", 4, 18.0, "ITPL Main Rd, Whitefield, Bengaluru"));
        stations.add(new ChargingStation("S010", "Ather Grid - Koramangala",
                12.9352, 77.6245, "AC_FAST", 6, 12.0, "80 Feet Rd, Koramangala, Bengaluru"));
        stations.add(new ChargingStation("S011", "ChargeZone - Hebbal",
                13.0458, 77.5970, "DC_FAST", 2, 20.0, "Outer Ring Road, Hebbal, Bengaluru"));

        // Hyderabad
        stations.add(new ChargingStation("S012", "Tata Power - HITEC City",
                17.4432, 78.3773, "DC_FAST", 4, 18.0, "HITEC City, Hyderabad, Telangana"));
        stations.add(new ChargingStation("S013", "BESCOM - Banjara Hills",
                17.4157, 78.4480, "AC_FAST", 3, 10.0, "Banjara Hills, Hyderabad"));

        // Chennai
        stations.add(new ChargingStation("S014", "TANGEDCO - T Nagar",
                13.0418, 80.2341, "AC_FAST", 4, 10.0, "T Nagar, Chennai, Tamil Nadu"));
        stations.add(new ChargingStation("S015", "Ather Grid - Velachery",
                12.9850, 80.2198, "AC_FAST", 6, 12.0, "Velachery, Chennai"));

        // Pune
        stations.add(new ChargingStation("S016", "Tata Power - Kothrud",
                18.5074, 73.8077, "AC_FAST", 4, 12.0, "Kothrud, Pune, Maharashtra"));

        // Jaipur
        stations.add(new ChargingStation("S017", "ChargeZone - Malviya Nagar",
                26.8440, 75.7802, "AC_FAST", 2, 10.0, "Malviya Nagar, Jaipur, Rajasthan"));

        // Mark some as slightly busy
        stations.get(0).setAvailablePorts(2);
        stations.get(5).setAvailablePorts(1);
        stations.get(8).setAvailablePorts(3);

        return stations;
    }
}
