import java.util.Scanner;

/**
 * Console menu for the ride-sharing system.
 *
 * At start-up it loads riders, drivers and rides from three CSV files
 * (in that order, because rides refer to existing riders and drivers),
 * then shows a menu in a loop until the user chooses 0.
 */
public class Main {
    static Scanner input = new Scanner(System.in);                   // keyboard input
    static RideSharingSystem system = new RideSharingSystem();       // the system being used

    /**
     * Program entry point: loads the three CSV files, then shows the menu
     * and runs the chosen option until the user enters 0.
     */
    public static void main(String[] args) {
        // Load the data files; riders and drivers must be loaded before rides
        if (!system.loadRidersFromCSV("riders_100.csv"))
            System.out.println("Could not open riders_100.csv");
        if (!system.loadDriversFromCSV("drivers_30.csv"))
            System.out.println("Could not open drivers_30.csv");
        if (!system.loadRidesFromCSV("rides_40.csv"))
            System.out.println("Could not open rides_40.csv");

        // Main menu loop: show the menu, read a choice, run it, repeat until 0
        int choice;
        do {
            printMenu();
            choice = readInt("Enter your choice: ");
            switch (choice) {
                // ----- Riders -----
                case 1:
                    printRiders(system.getAllRiders());
                    break;
                case 2:
                    printRiders(system.searchRidersByHomeCity(readText("Home city: ")));
                    break;
                case 3:
                    printRiders(system.searchRidersByName(readText("Full name: ")));
                    break;
                case 4:
                    addRider();
                    break;
                // ----- Drivers -----
                case 5:
                    printDrivers(system.getAllDrivers());
                    break;
                case 6:
                    VehicleType type = readVehicleType();
                    if (type != null) // null means the user typed an unknown type
                        printDrivers(system.searchDriversByVehicleType(type));
                    break;
                case 7:
                    addDriver();
                    break;
                // ----- Rides -----
                case 8:
                    printRides(system.getAllRidesAlphabetically());
                    break;
                case 9:
                    String location = readText("Pickup location: ");
                    printRides(system.searchRidesByPickupLocation(location));
                    break;
                case 10:
                    printRides(system.searchRidesByRiderName(readText("Rider full name: ")));
                    break;
                case 11:
                    String place = readText("Pickup location of the shared ride: ");
                    printRiders(system.getSharedRideParticipants(place));
                    break;
                case 12:
                    addRide();
                    break;
                case 0:
                    System.out.println("Goodbye!");
                    break;
                default:
                    System.out.println("Wrong choice, try again.");
            }
        } while (choice != 0);
    }

    /** Prints the list of menu options. */
    static void printMenu() {
        System.out.println();
        System.out.println("===== Ride-Sharing System =====");
        System.out.println("1. List all riders");
        System.out.println("2. Search for riders by home city");
        System.out.println("3. Search for riders by name");
        System.out.println("4. Add a rider");
        System.out.println("5. List all drivers");
        System.out.println("6. Search for drivers by vehicle type");
        System.out.println("7. Add a driver");
        System.out.println("8. List all rides alphabetically by pickup location");
        System.out.println("9. Search for rides by pickup location");
        System.out.println("10. Search for rides by rider name");
        System.out.println("11. List the participants of a shared ride by pickup location");
        System.out.println("12. Add a ride");
        System.out.println("0. Exit");
    }

    // ----- Printing helpers -----
    // All three use the same traversal of the course LinkedList:
    // loop while current is not the last element, then print the last one after the loop.

    /** Prints every rider in the list, or "No results found." if it is empty. */
    static void printRiders(LinkedList<IRider> list) {
        if (list.empty()) {
            System.out.println("No results found.");
            return;
        }
        list.findFirst();
        while (!list.last()) {
            System.out.println(list.retrieve());
            list.findNext();
        }
        System.out.println(list.retrieve()); // last element
    }

    /** Prints every driver in the list, or "No results found." if it is empty. */
    static void printDrivers(LinkedList<IDriver> list) {
        if (list.empty()) {
            System.out.println("No results found.");
            return;
        }
        list.findFirst();
        while (!list.last()) {
            System.out.println(list.retrieve());
            list.findNext();
        }
        System.out.println(list.retrieve());
    }

    /** Prints every ride in the list, or "No results found." if it is empty. */
    static void printRides(LinkedList<IRide> list) {
        if (list.empty()) {
            System.out.println("No results found.");
            return;
        }
        list.findFirst();
        while (!list.last()) {
            System.out.println(list.retrieve());
            list.findNext();
        }
        System.out.println(list.retrieve());
    }

    // ----- Menu actions that add data -----

    /**
     * Option 4: reads a rider's details and adds the rider.
     * The Rider constructor throws IllegalArgumentException for invalid data
     * (e.g. a phone that is not 10 digits); that message is shown to the user.
     */
    static void addRider() {
        int id = readInt("Rider ID: ");
        String name = readText("Full name: ");
        String email = readText("Email: ");
        String phone = readText("Phone (10 digits): ");
        String city = readText("Home city: ");
        try {
            Rider rider = new Rider(email, city, id, phone, name);
            if (system.addRider(rider))
                System.out.println("Rider added.");
            else
                System.out.println("Failed: this ID or this email is already used.");
        } catch (IllegalArgumentException e) {
            System.out.println("Failed: " + e.getMessage());
        }
    }

    /**
     * Option 7: reads a driver's details and adds the driver.
     * Invalid phone or plate format is reported through IllegalArgumentException.
     */
    static void addDriver() {
        int id = readInt("Driver ID: ");
        String name = readText("Full name: ");
        String phone = readText("Phone (10 digits): ");
        String plate = readText("Vehicle plate (like ABC1234): ");
        VehicleType type = readVehicleType();
        if (type == null)
            return; // unknown vehicle type, message already printed
        try {
            Driver driver = new Driver(id, name, phone, plate, type);
            if (system.addDriver(driver))
                System.out.println("Driver added.");
            else
                System.out.println("Failed: this ID or this plate is already used.");
        } catch (IllegalArgumentException e) {
            System.out.println("Failed: " + e.getMessage());
        }
    }

    /**
     * Option 12: reads the details of a private (P) or shared (S) ride and
     * schedules it. The system itself checks IDs, time order and conflicts.
     */
    static void addRide() {
        String kind = readText("Private or shared ride? (P/S): ").toUpperCase();
        if (!kind.equals("P") && !kind.equals("S")) {
            System.out.println("Failed: answer P or S.");
            return;
        }
        String pickupLocation = readText("Pickup location: ");
        String pickupText = readText("Pickup date/time (MM/DD/YYYY HH:MM): ");
        String dropoffText = readText("Drop-off date/time (MM/DD/YYYY HH:MM): ");
        String dropoffLocation = readText("Drop-off location: ");
        int driverId = readInt("Driver ID: ");

        // Convert the typed text into DateTime objects; any bad format is caught here
        IDateTime pickupTime;
        IDateTime dropoffTime;
        try {
            pickupTime = DateTime.parse(pickupText);
            dropoffTime = DateTime.parse(dropoffText);
        } catch (Exception e) {
            System.out.println("Failed: write the date/time like 10/28/2026 08:45");
            return;
        }

        boolean ok;
        if (kind.equals("P")) {
            // Private ride: one rider
            int riderId = readInt("Rider ID: ");
            ok = system.schedulePrivateRide(pickupLocation, pickupTime, dropoffTime,
                                            dropoffLocation, riderId, driverId);
        } else {
            // Shared ride: read how many riders, then each rider ID
            int n = readInt("How many riders? (at least 2): ");
            if (n < 2) {
                System.out.println("Failed: a shared ride needs at least 2 riders.");
                return;
            }
            int[] riderIds = new int[n];
            for (int i = 0; i < n; i++)
                riderIds[i] = readInt("Rider ID " + (i + 1) + ": ");
            ok = system.scheduleSharedRide(pickupLocation, pickupTime, dropoffTime,
                                           dropoffLocation, riderIds, driverId);
        }
        if (ok)
            System.out.println("Ride scheduled.");
        else
            System.out.println("Failed: wrong ID, wrong times, or someone is busy then.");
    }

    // ----- Input helpers -----

    /** Shows a prompt and returns the line the user types, without extra spaces. */
    static String readText(String message) {
        System.out.print(message);
        return input.nextLine().trim();
    }

    /** Shows a prompt and keeps asking until the user types a valid whole number. */
    static int readInt(String message) {
        int number = 0;
        boolean ok = false;
        while (!ok) {
            String text = readText(message);
            try {
                number = Integer.parseInt(text);
                ok = true;
            } catch (NumberFormatException e) {
                System.out.println("Please type a whole number.");
            }
        }
        return number;
    }

    /**
     * Reads a vehicle type (case-insensitive) and converts it to the enum.
     * Returns null and prints a message if the text is not a known type.
     */
    static VehicleType readVehicleType() {
        String text = readText("Vehicle type (SEDAN, LUXURY_SEDAN, SUV, VAN): ");
        text = text.toUpperCase();
        try {
            return VehicleType.valueOf(text);
        } catch (IllegalArgumentException e) {
            System.out.println("Unknown vehicle type.");
            return null;
        }
    }
}
