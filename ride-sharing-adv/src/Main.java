import java.util.Scanner;

/**
 * Console menu for the Ride-Sharing System.
 *
 * At start-up it loads riders, drivers and rides from the three CSV files (in
 * that order, because rides refer to existing riders and drivers) and prints
 * how many records were loaded from each. Then it shows the menu in a loop
 * until the user chooses 0 or the input ends.
 */
public class Main {
    static Scanner input = new Scanner(System.in);                   // keyboard input
    static RideSharingSystem system = new RideSharingSystem();       // the system being used

    /** Program entry point: loads the CSV files, then runs the menu until the user enters 0. */
    public static void main(String[] args) {
        loadFiles();

        int choice;
        do {
            printMenu();
            choice = readInt("Enter your choice: ");
            runOption(choice);
        } while (choice != 0);
    }

    /** Loads riders, drivers and rides (in this order) and prints how many records each file gave. */
    static void loadFiles() {
        report("riders", "riders_100.csv", system.loadRidersFromCSV("riders_100.csv"));
        report("drivers", "drivers_30.csv", system.loadDriversFromCSV("drivers_30.csv"));
        report("rides", "rides_40.csv", system.loadRidesFromCSV("rides_40.csv"));
    }

    /** Prints the result of one load: the number of records, or an error if the file was not found. */
    static void report(String what, String fileName, int count) {
        if (count < 0)
            System.out.println("Could not open " + fileName);
        else
            System.out.println("Loaded " + count + " " + what + " from " + fileName);
    }

    /** Runs the menu option chosen by the user. */
    static void runOption(int choice) {
        switch (choice) {
            case 1:
                printList(system.getAllRiders());
                break;
            case 2:
                searchRiderById();
                break;
            case 3:
                printList(system.searchRidersByHomeCity(readRequired("Home city: ")));
                break;
            case 4:
                printList(system.getAllRidesAlphabetically());
                break;
            case 5:
                showSchedule();
                break;
            case 6:
                showIndexStatistics();
                break;
            case 7:
                addRider();
                break;
            case 8:
                listRidesInRange();
                break;
            case 9:
                findAvailableDrivers();
                break;
            case 10:
                addRide();
                break;
            case 11:
                cancelRide();
                break;
            case 12:
                removeRider();
                break;
            case 0:
                System.out.println("Goodbye!");
                break;
            default:
                System.out.println("Wrong choice, try again.");
        }
    }

    /** Prints the menu. */
    static void printMenu() {
        System.out.println();
        System.out.println("===== Ride-Sharing System =====");
        System.out.println("1. List all riders");
        System.out.println("2. Search for a rider by ID (and show the key comparisons)");
        System.out.println("3. Search for riders by home city");
        System.out.println("4. List all rides alphabetically by pickup location");
        System.out.println("5. Show the schedule of a rider or a driver");
        System.out.println("6. Show the size and height of the nine indexes");
        System.out.println("7. Add a rider");
        System.out.println("8. List the rides whose pickup time is in a range");
        System.out.println("9. Find the available drivers of a vehicle type for a time slot");
        System.out.println("10. Add a ride");
        System.out.println("11. Cancel a ride");
        System.out.println("12. Remove a rider");
        System.out.println("0. Exit");
    }

    // ===== Rider options =====================================================

    /** Option 2: finds a rider by ID and shows how many nodes the search visited. */
    static void searchRiderById() {
        int id = readInt("Rider ID: ");
        IRider rider = system.searchRiderById(id);
        if (rider == null)
            System.out.println("No rider with ID " + id);
        else
            System.out.println(rider);
        System.out.println("Key comparisons: " + system.nbKeyCompRiderById(id));
    }

    /** Option 7: reads the details of a rider and adds the rider to the system. */
    static void addRider() {
        int id = readInt("ID: ");
        String name = readRequired("Full name: ");
        String email = readRequired("Email: ");
        String phone = readPhone("Phone (10 digits): ");
        String city = readRequired("Home city: ");
        try {
            // Rider constructor order is (id, name, email, phone, homeCity)
            Rider rider = new Rider(id, name, email, phone, city);
            if (system.addRider(rider))
                System.out.println("Rider added.");
            else
                System.out.println("A rider with this ID already exists.");
        } catch (IllegalArgumentException e) {
            System.out.println("Could not add the rider: " + e.getMessage());
        }
    }

    /** Option 12: removes a rider and, with the rider, the rides that depend on them. */
    static void removeRider() {
        int id = readInt("Rider ID: ");
        if (system.removeRider(id))
            System.out.println("Rider removed.");
        else
            System.out.println("No rider with ID " + id);
    }

    // ===== Ride, schedule and driver options =================================

    /** Option 5: lists the rides of one rider or one driver in time order. */
    static void showSchedule() {
        String kind = readText("Rider or driver (R/D): ");
        while (!kind.equalsIgnoreCase("R") && !kind.equalsIgnoreCase("D")) {
            System.out.println("Please type R or D.");
            kind = readText("Rider or driver (R/D): ");
        }
        boolean isRider = kind.equalsIgnoreCase("R");
        int id = readInt(isRider ? "Rider ID: " : "Driver ID: ");
        IPerson person;
        if (isRider)
            person = system.searchRiderById(id);
        else
            person = system.searchDriverById(id);
        if (person == null) {
            System.out.println("No " + (isRider ? "rider" : "driver") + " with ID " + id);
            return;
        }
        System.out.println(person);
        printList(person.getSchedule().inOrder());
    }

    /** Option 6: prints each index with its size, its height and the smallest height possible for that size. */
    static void showIndexStatistics() {
        System.out.printf("%-26s %5s %7s %8s%n", "Index", "Size", "Height", "Minimum");
        for (IndexName name : IndexName.values()) {
            int size = system.indexSize(name);
            System.out.printf("%-26s %5d %7d %8d%n", name, size, system.indexHeight(name), minimalHeight(size));
        }
    }

    /** Smallest height of a binary tree with n nodes: the first h with 2^h - 1 >= n. */
    static int minimalHeight(int n) {
        int height = 0;
        long capacity = 0;
        while (capacity < n) {
            capacity = 2 * capacity + 1;
            height++;
        }
        return height;
    }

    /** Option 8: lists the rides whose pickup time lies in a range (both ends included). */
    static void listRidesInRange() {
        IDateTime from = readDateTime("From (MM/DD/YYYY HH:MM): ");
        IDateTime to = readDateTime("To (MM/DD/YYYY HH:MM): ");
        while (to.compareTo(from) < 0) {
            System.out.println("The end of the range cannot be earlier than its start.");
            to = readDateTime("To (MM/DD/YYYY HH:MM): ");
        }
        printList(system.searchRidesByPickupTimeRange(from, to));
    }

    /** Option 9: lists the drivers of a vehicle type who are free during a time slot. */
    static void findAvailableDrivers() {
        VehicleType type = readVehicleType();
        ITimeSlot slot = readTimeSlot();
        printList(system.findAvailableDrivers(slot, type));
    }

    /** Option 10: reads a private or shared ride and schedules it. */
    static void addRide() {
        String kind = readText("Private or shared (P/S): ");
        while (!kind.equalsIgnoreCase("P") && !kind.equalsIgnoreCase("S")) {
            System.out.println("Please type P or S.");
            kind = readText("Private or shared (P/S): ");
        }
        String pickup = readRequired("Pickup location: ");
        String dropoff = readRequired("Drop-off location: ");
        ITimeSlot slot = readTimeSlot();
        int driverId = readInt("Driver ID: ");
        int rideId;
        if (kind.equalsIgnoreCase("P"))
            rideId = system.schedulePrivateRide(pickup, dropoff, slot, readInt("Rider ID: "), driverId);
        else
            rideId = system.scheduleSharedRide(pickup, dropoff, slot, readRiderIds(), driverId);
        if (rideId == -1)
            System.out.println("Could not schedule the ride: the driver and every rider must exist"
                    + " and be free during this time.");
        else
            System.out.println("Ride scheduled with ID " + rideId);
    }

    /** Option 11: cancels a ride. */
    static void cancelRide() {
        int id = readInt("Ride ID: ");
        if (system.cancelRide(id))
            System.out.println("Ride cancelled.");
        else
            System.out.println("No ride with ID " + id);
    }

    // ===== Input and output helpers ==========================================

    /** Prints every element of the list on its own line, or a "no results" message. */
    static <T> void printList(LinkedList<T> list) {
        if (list.empty()) {
            System.out.println("No results.");
            return;
        }
        list.findFirst();
        while (true) {
            System.out.println(list.retrieve());
            if (list.last())
                break;
            list.findNext();
        }
    }

    /** Prints the message and returns the line the user types, without surrounding spaces. Exits if the input ends. */
    static String readText(String message) {
        System.out.print(message);
        if (!input.hasNextLine()) {
            System.out.println();
            System.out.println("End of input. Goodbye!");
            System.exit(0);
        }
        return input.nextLine().trim();
    }

    /** Asks again until the user types something. */
    static String readRequired(String message) {
        String text = readText(message);
        while (text.isEmpty()) {
            System.out.println("This value cannot be empty.");
            text = readText(message);
        }
        return text;
    }

    /** Prints the message and asks again until the user types a whole number. */
    static int readInt(String message) {
        while (true) {
            try {
                return Integer.parseInt(readText(message));
            } catch (NumberFormatException e) {
                System.out.println("Please type a whole number.");
            }
        }
    }

    /** Asks again until the user types exactly 10 digits. */
    static String readPhone(String message) {
        String text = readText(message);
        while (!text.matches("[0-9]{10}")) {
            System.out.println("The phone number must be exactly 10 digits.");
            text = readText(message);
        }
        return text;
    }

    /** Asks again until the user types a date and time exactly in the form MM/DD/YYYY HH:MM. */
    static IDateTime readDateTime(String message) {
        while (true) {
            String text = readText(message);
            try {
                IDateTime value = DateTime.parse(text);
                if (value.format().equals(text))
                    return value;
            } catch (RuntimeException e) {
                // Fall through to the message below
            }
            System.out.println("Please use the form MM/DD/YYYY HH:MM, for example 09/05/2026 14:30.");
        }
    }

    /** Reads a start and an end, asking for the end again until it is after the start. */
    static ITimeSlot readTimeSlot() {
        IDateTime start = readDateTime("Start (MM/DD/YYYY HH:MM): ");
        IDateTime end = readDateTime("End (MM/DD/YYYY HH:MM): ");
        while (end.compareTo(start) <= 0) {
            System.out.println("The end must be after the start.");
            end = readDateTime("End (MM/DD/YYYY HH:MM): ");
        }
        return new TimeSlot(start, end);
    }

    /** Asks again until the user types the name of a vehicle type. */
    static VehicleType readVehicleType() {
        while (true) {
            String text = readText("Vehicle type (SEDAN, LUXURY_SEDAN, SUV, VAN): ");
            for (VehicleType type : VehicleType.values()) {
                if (type.name().equalsIgnoreCase(text))
                    return type;
            }
            System.out.println("Unknown vehicle type.");
        }
    }

    /** Asks again until the user types at least two different rider IDs, separated by spaces, commas or semicolons. */
    static int[] readRiderIds() {
        while (true) {
            String[] parts = readText("Rider IDs (two or more): ").split("[ ,;]+");
            try {
                int[] ids = new int[parts.length];
                boolean repeated = false;
                for (int i = 0; i < parts.length; i++) {
                    ids[i] = Integer.parseInt(parts[i]);
                    for (int j = 0; j < i; j++)
                        repeated = repeated || ids[j] == ids[i];
                }
                if (ids.length >= 2 && !repeated)
                    return ids;
            } catch (NumberFormatException e) {
                // Fall through to the message below
            }
            System.out.println("Please type at least two different whole numbers.");
        }
    }
}
