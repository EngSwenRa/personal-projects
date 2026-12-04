import java.util.Scanner;

/**
 * Console menu for the Ride-Sharing System (Phase 2).
 *
 * At start-up it loads riders, drivers and rides from the three CSV files (in
 * that order, because rides refer to existing riders and drivers) and prints
 * how many records were loaded from each. Then it shows the menu in a loop
 * until the user chooses 0.
 *
 * The menu shell and the input
 * helpers are the starting point; each person fills only the cases of their
 * own options (between the "===== NAME" markers). Cases that are not written
 * yet print a "not implemented yet" message.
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
            try {
                runOption(choice);
            } catch (UnsupportedOperationException e) {
                // The method is still a stub: say so instead of crashing.
                System.out.println("Not implemented yet: " + e.getMessage());
            }
        } while (choice != 0);
    }

    /** Loads riders, drivers and rides (in this order) and prints how many records each file gave. */
    static void loadFiles() {
        report("riders", "riders_100.csv", system.loadRidersFromCSV("riders_100.csv"));
        try {
            report("drivers", "drivers_30.csv", system.loadDriversFromCSV("drivers_30.csv"));
            report("rides", "rides_40.csv", system.loadRidesFromCSV("rides_40.csv"));
        } catch (UnsupportedOperationException e) {
            System.out.println("Not implemented yet: " + e.getMessage());
        }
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
            // ===== RAYAN: riders (options 1, 2, 3, 7, 12) =====
            case 1:
                printList(system.getAllRiders());
                break;
            case 2:
                searchRiderById();
                break;
            case 3:
                printList(system.searchRidersByHomeCity(readText("Home city: ")));
                break;
            case 7:
                addRider();
                break;
            case 12:
                removeRider();
                break;
            // ===== END RAYAN =====

            // ===== RIDES: drivers, schedules, statistics (options 5, 6, 9) =====
            case 5:
            case 6:
            case 9:
                System.out.println("Option " + choice + " is not implemented yet (Member C).");
                break;
            // ===== END RIDES =====

            // ===== DRIVERS: rides (options 4, 8, 10, 11) =====
            case 4:
            case 8:
            case 10:
            case 11:
                System.out.println("Option " + choice + " is not implemented yet (Member B).");
                break;
            // ===== END DRIVERS =====

            case 0:
                System.out.println("Goodbye!");
                break;
            default:
                System.out.println("Wrong choice, try again.");
        }
    }

    /** Prints the menu, numbered exactly as in the assignment. */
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

    // ===== RAYAN: rider options ==============================================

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
        String name = readText("Full name: ");
        String email = readText("Email: ");
        String phone = readText("Phone (10 digits): ");
        String city = readText("Home city: ");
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

    // ===== END RAYAN =========================================================

    // ===== Shared helpers (used by all three) ================================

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

    /** Prints the message and returns the line the user types, without surrounding spaces. */
    static String readText(String message) {
        System.out.print(message);
        return input.nextLine().trim();
    }

    /** Prints the message and asks again until the user types a whole number. */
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
}
