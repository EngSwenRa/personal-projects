/**
 * Plain-Java tests for the system. Run from the repository root so the CSV files are found.
 * Exits with status 1 if any check fails.
 */
public class RideSharingSystemTest {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        testLoading();
        testIndexStatistics();
        testDriverValidation();
        testDuplicates();
        testSchedulingConflicts();
        testSharedRideFailuresAreAtomic();
        testRideLoadingSkipsBadLines();
        testCancel();
        testQueries();
        testAvailability();
        testRemoveRider();
        testRemoveDriver();
        testBstEdgeCases();

        System.out.println(passed + " checks passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ----- check helpers -----

    private static void check(boolean condition, String what) {
        if (condition) {
            passed++;
        } else {
            failed++;
            System.out.println("FAIL: " + what);
        }
    }

    private static void checkEquals(Object expected, Object actual, String what) {
        check(expected == null ? actual == null : expected.equals(actual),
                what + " (expected " + expected + ", got " + actual + ")");
    }

    private static void checkThrows(Runnable action, String what) {
        try {
            action.run();
            check(false, what + " (nothing thrown)");
        } catch (IllegalArgumentException e) {
            check(true, what);
        }
    }

    private static <T> int count(LinkedList<T> list) {
        if (list.empty()) {
            return 0;
        }
        int n = 1;
        list.findFirst();
        while (!list.last()) {
            list.findNext();
            n++;
        }
        return n;
    }

    private static <T> T get(LinkedList<T> list, int position) {
        list.findFirst();
        for (int i = 0; i < position; i++) {
            list.findNext();
        }
        return list.retrieve();
    }

    private static String rideIds(LinkedList<IRide> list) {
        String s = "";
        for (int i = 0; i < count(list); i++) {
            s += get(list, i).getRideId() + ";";
        }
        return s;
    }

    private static String riderIds(LinkedList<IRider> list) {
        String s = "";
        for (int i = 0; i < count(list); i++) {
            s += get(list, i).getId() + ";";
        }
        return s;
    }

    private static String driverIds(LinkedList<IDriver> list) {
        String s = "";
        for (int i = 0; i < count(list); i++) {
            s += get(list, i).getId() + ";";
        }
        return s;
    }

    private static IDateTime at(String text) {
        return DateTime.parse(text);
    }

    private static ITimeSlot slot(String start, String end) {
        return new TimeSlot(at(start), at(end));
    }

    private static ITimeSlot day(String start, String end) {
        return slot("01/10/2027 " + start, "01/10/2027 " + end);
    }

    private static String sizes(RideSharingSystem s) {
        String out = "";
        for (IndexName name : IndexName.values()) {
            out += s.indexSize(name) + "/" + s.indexHeight(name) + " ";
        }
        return out;
    }

    private static Rider rider(int id, String name) {
        return new Rider(id, name, "r" + id + "@example.com", "0500000000", "Town");
    }

    private static Driver driver(int id, String plate, VehicleType type) {
        return new Driver(id, "Driver " + id, "0500000000", plate, type);
    }

    /** Four riders (1 and 4 share a name) and three drivers (1 and 3 are sedans). */
    private static RideSharingSystem small() {
        RideSharingSystem s = new RideSharingSystem();
        s.addRider(rider(1, "Sam Sample"));
        s.addRider(rider(2, "Rider Two"));
        s.addRider(rider(3, "Rider Three"));
        s.addRider(rider(4, "Sam Sample"));
        s.addDriver(driver(1, "AAA0001", VehicleType.SEDAN));
        s.addDriver(driver(2, "BBB0002", VehicleType.VAN));
        s.addDriver(driver(3, "CCC0003", VehicleType.SEDAN));
        return s;
    }

    private static RideSharingSystem loaded() {
        RideSharingSystem s = new RideSharingSystem();
        s.loadRidersFromCSV("riders_100.csv");
        s.loadDriversFromCSV("drivers_30.csv");
        s.loadRidesFromCSV("rides_40.csv");
        return s;
    }

    // ----- tests -----

    private static void testLoading() {
        RideSharingSystem s = new RideSharingSystem();
        checkEquals(100, s.loadRidersFromCSV("riders_100.csv"), "riders loaded");
        checkEquals(30, s.loadDriversFromCSV("drivers_30.csv"), "drivers loaded");
        checkEquals(40, s.loadRidesFromCSV("rides_40.csv"), "rides loaded");
        checkEquals(100, count(s.getAllRiders()), "all riders");
        checkEquals(30, count(s.getAllDrivers()), "all drivers");
        checkEquals(40, count(s.getAllRidesAlphabetically()), "all rides");
        checkEquals(-1, s.loadRidersFromCSV("no_such_file.csv"), "missing riders file");
        checkEquals(-1, s.loadDriversFromCSV("no_such_file.csv"), "missing drivers file");
        checkEquals(-1, s.loadRidesFromCSV("no_such_file.csv"), "missing rides file");
        checkEquals(0, s.loadDriversFromCSV("drivers_30.csv"), "reloading drivers adds nothing");
        checkEquals(0, s.loadRidesFromCSV("rides_40.csv"), "reloading rides conflicts everywhere");
    }

    private static void testIndexStatistics() {
        RideSharingSystem empty = new RideSharingSystem();
        for (IndexName name : IndexName.values()) {
            checkEquals(0, empty.indexSize(name), "empty size " + name);
            checkEquals(0, empty.indexHeight(name), "empty height " + name);
        }
        RideSharingSystem s = loaded();
        int[] size = {100, 96, 28, 30, 30, 4, 40, 24, 40};
        int[] height = {100, 13, 11, 30, 7, 3, 40, 11, 10};
        IndexName[] names = IndexName.values();
        for (int i = 0; i < names.length; i++) {
            checkEquals(size[i], s.indexSize(names[i]), "size " + names[i]);
            checkEquals(height[i], s.indexHeight(names[i]), "height " + names[i]);
        }
        checkThrows(() -> s.indexSize(null), "indexSize(null)");
        checkThrows(() -> s.indexHeight(null), "indexHeight(null)");
        checkEquals(1, s.nbKeyCompRiderById(1), "first rider is the root");
        checkEquals(100, s.nbKeyCompRiderById(100), "ascending IDs give a chain");
        checkEquals(7, Main.minimalHeight(100), "minimal height of 100");
        checkEquals(3, Main.minimalHeight(4), "minimal height of 4");
        checkEquals(2, Main.minimalHeight(3), "minimal height of 3");
        checkEquals(0, Main.minimalHeight(0), "minimal height of 0");
    }

    private static void testDriverValidation() {
        check(Driver.isValidPlate("ABC1234"), "valid plate");
        check(Driver.isValidPlate("AZA0909"), "boundary characters");
        String[] bad = {null, "", "ABC123", "ABC12345", "abc1234", "AB11234", "ABCD234",
            "ABC12A4", "@BC1234", "[BC1234", "ABC/234", "ABC:234", "ABC 234"};
        for (String plate : bad) {
            check(!Driver.isValidPlate(plate), "invalid plate " + plate);
            checkThrows(() -> driver(1, plate, VehicleType.SUV), "constructor rejects " + plate);
        }
        checkThrows(() -> driver(1, "ABC1234", null), "null vehicle type");
        checkThrows(() -> new Driver(1, "D", "12345", "ABC1234", VehicleType.SUV), "bad phone");
        Driver low = driver(Integer.MIN_VALUE, "ABC1234", VehicleType.SUV);
        Driver high = driver(Integer.MAX_VALUE, "ABC1235", VehicleType.SUV);
        check(low.compareTo(high) < 0 && high.compareTo(low) > 0 && low.compareTo(low) == 0,
                "compareTo by ID without overflow");
        check(low.toString().contains("ABC1234") && low.toString().contains("SUV"), "toString");

        ITimeSlot t = day("10:00", "11:00");
        IDriver d = driver(1, "ABC1234", VehicleType.SUV);
        IRider r = rider(1, "R");
        checkThrows(() -> new PrivateRide(1, "A", "B", t, d, null), "null rider");
        checkThrows(() -> new PrivateRide(1, null, "B", t, d, r), "null pickup");
        checkThrows(() -> new PrivateRide(1, "A", null, t, d, r), "null dropoff");
        checkThrows(() -> new PrivateRide(1, "A", "B", null, d, r), "null slot");
        checkThrows(() -> new PrivateRide(1, "A", "B", t, null, r), "null driver");
        PrivateRide ride = new PrivateRide(5, "A", "B", t, d, r);
        check(ride.getRider() == r && ride.hasRider(1) && !ride.hasRider(2), "private ride rider");
        check(ride.toString().startsWith("Private Ride #5"), "private ride toString");
    }

    private static void testDuplicates() {
        RideSharingSystem s = small();
        String before = sizes(s);
        check(!s.addDriver(driver(1, "ZZZ9999", VehicleType.LUXURY_SEDAN)), "duplicate driver ID");
        check(!s.addDriver(driver(9, "AAA0001", VehicleType.LUXURY_SEDAN)), "duplicate plate");
        check(!s.addDriver(null), "null driver");
        check(!s.addRider(rider(1, "Another Name")), "duplicate rider ID");
        checkEquals(before, sizes(s), "rejected records change no index");
        checkEquals(null, s.searchDriverById(9), "rejected driver not found");
        checkEquals("", driverIds(s.searchDriversByVehicleType(VehicleType.LUXURY_SEDAN)), "no luxury driver");
        check(s.addDriver(driver(9, "ZZZ9999", VehicleType.LUXURY_SEDAN)), "ID and plate still free");
    }

    private static void testSchedulingConflicts() {
        RideSharingSystem s = small();
        checkEquals(1, s.schedulePrivateRide("A", "B", day("10:00", "11:00"), 1, 1), "first ride");
        checkEquals(-1, s.schedulePrivateRide("A", "B", day("10:30", "11:30"), 2, 1), "driver busy");
        checkEquals(-1, s.schedulePrivateRide("A", "B", day("09:30", "10:01"), 1, 2), "rider busy");
        checkEquals(-1, s.schedulePrivateRide("A", "B", day("09:00", "12:00"), 1, 2), "containing slot");
        checkEquals(-1, s.schedulePrivateRide("A", "B", day("10:15", "10:45"), 1, 2), "contained slot");
        checkEquals(-1, s.schedulePrivateRide("A", "B", day("10:00", "11:00"), 1, 2), "same slot");
        checkEquals(2, s.schedulePrivateRide("A", "B", day("11:00", "12:00"), 1, 1), "touching after");
        checkEquals(3, s.schedulePrivateRide("A", "B", day("09:00", "10:00"), 1, 1), "touching before");
        checkEquals(-1, s.schedulePrivateRide("A", "B", day("13:00", "14:00"), 99, 1), "unknown rider");
        checkEquals(-1, s.schedulePrivateRide("A", "B", day("13:00", "14:00"), 1, 99), "unknown driver");
        checkEquals(-1, s.schedulePrivateRide(null, "B", day("13:00", "14:00"), 1, 1), "null pickup");
        checkEquals(-1, s.schedulePrivateRide("A", "B", null, 1, 1), "null slot");
        checkEquals(4, s.schedulePrivateRide("A", "B", day("13:00", "14:00"), 1, 1), "failures use no ID");
        checkEquals("3;1;2;4;", rideIds(s.searchRiderById(1).getSchedule().inOrder()), "schedule in time order");
    }

    private static void testSharedRideFailuresAreAtomic() {
        RideSharingSystem s = small();
        checkEquals(1, s.schedulePrivateRide("A", "B", day("10:00", "11:00"), 3, 2), "blocking ride");
        String before = sizes(s);
        ITimeSlot t = day("10:00", "11:00");
        int[][] bad = {null, {}, {1}, {1, 1}, {1, 2, 1}, {1, 99}, {1, 2, 3}};
        for (int[] ids : bad) {
            checkEquals(-1, s.scheduleSharedRide("C", "D", t, ids, 1), "bad shared ride");
        }
        checkEquals(-1, s.scheduleSharedRide("C", "D", t, new int[] {1, 2}, 2), "driver busy");
        checkEquals(-1, s.scheduleSharedRide("C", "D", t, new int[] {1, 2}, 99), "unknown driver");
        checkEquals(before, sizes(s), "failed shared rides change no index");
        check(s.searchRiderById(1).getSchedule().empty(), "rider 1 untouched");
        check(s.searchRiderById(2).getSchedule().empty(), "rider 2 untouched");
        check(s.searchDriverById(1).getSchedule().empty(), "driver 1 untouched");
        checkEquals(2, s.scheduleSharedRide("C", "D", t, new int[] {2, 1}, 1), "ID only advances on success");
        checkEquals("1;2;", riderIds(s.getSharedRideParticipants(2)), "participants by ID");
    }

    private static void testRideLoadingSkipsBadLines() {
        RideSharingSystem s = small();
        try {
            java.io.File file = java.io.File.createTempFile("rides", ".csv");
            file.deleteOnExit();
            java.io.PrintWriter out = new java.io.PrintWriter(file);
            out.println("PRIVATE,A,01/10/2027 08:00,01/10/2027 09:00,B,1,1");
            out.println("");
            out.println("OTHER,A,01/10/2027 10:00,01/10/2027 11:00,B,1,1");
            out.println("PRIVATE,A,01/10/2027 10:00,01/10/2027 11:00,B,1,1;2");
            out.println("SHARED,A,01/10/2027 10:00,01/10/2027 11:00,B,1,1");
            out.println("PRIVATE,A,01/10/2027 11:00,01/10/2027 10:00,B,1,1");
            out.println("PRIVATE,A,yesterday,01/10/2027 11:00,B,1,1");
            out.println("PRIVATE,A,01/10/2027 10:00,01/10/2027 11:00,B,x,1");
            out.println("PRIVATE,A,01/10/2027 10:00,01/10/2027 11:00,B,1");
            out.println("SHARED,A,01/10/2027 10:00,01/10/2027 11:00,B,1,1;2");
            out.close();
            checkEquals(2, s.loadRidesFromCSV(file.getPath()), "only the good lines load");

            java.io.PrintWriter drivers = new java.io.PrintWriter(file);
            drivers.println("10,D,0500000000,DDD0010,VAN");
            drivers.println("11,D,0500000000,bad,VAN");
            drivers.println("12,D,0500000000,DDD0012,BOAT");
            drivers.println("x,D,0500000000,DDD0013,VAN");
            drivers.println("13,D,0500000000,DDD0013");
            drivers.println("14,D,0500000000,DDD0010,VAN");
            drivers.close();
            checkEquals(1, s.loadDriversFromCSV(file.getPath()), "only the good driver loads");
        } catch (java.io.IOException e) {
            check(false, "temporary file: " + e.getMessage());
        }
    }

    private static void testCancel() {
        RideSharingSystem s = small();
        String before = sizes(s);
        s.schedulePrivateRide("A", "B", day("08:00", "09:00"), 1, 1);
        s.scheduleSharedRide("A", "B", day("10:00", "11:00"), new int[] {1, 2, 3}, 1);
        check(s.cancelRide(2), "cancel shared");
        check(!s.cancelRide(2), "cancel twice");
        check(!s.cancelRide(99), "cancel unknown");
        check(s.searchRiderById(2).getSchedule().empty(), "removed from participant");
        checkEquals("1;", rideIds(s.searchDriverById(1).getSchedule().inOrder()), "driver keeps other ride");
        checkEquals("1;", rideIds(s.searchRidesByPickupLocation("A")), "location index keeps other ride");
        check(s.cancelRide(1), "cancel private");
        checkEquals(before, sizes(s), "all ride indexes empty again");
        check(s.searchRiderById(1).getSchedule().empty(), "rider schedule empty");
        checkEquals(3, s.schedulePrivateRide("A", "B", day("08:00", "09:00"), 1, 1), "IDs never reused");
    }

    private static void testQueries() {
        RideSharingSystem s = small();
        check(s.getAllRidesAlphabetically().empty(), "no rides yet");
        check(s.getAllDrivers() != null && s.searchRidesByRiderName("Sam Sample").empty(), "empty lists");
        s.schedulePrivateRide("Cedar", "X", day("12:00", "13:00"), 4, 1);          // 1
        s.schedulePrivateRide("Apple", "X", day("10:00", "11:00"), 1, 1);          // 2
        s.scheduleSharedRide("Birch", "X", day("08:00", "09:00"), new int[] {4, 1}, 2); // 3
        s.schedulePrivateRide("Apple", "X", day("08:00", "09:00"), 2, 3);          // 4
        checkEquals("2;4;3;1;", rideIds(s.getAllRidesAlphabetically()), "alphabetical, ties by ID");
        checkEquals("2;4;", rideIds(s.searchRidesByPickupLocation("Apple")), "by location");
        checkEquals("", rideIds(s.searchRidesByPickupLocation("apple")), "location match is exact");
        checkEquals("", rideIds(s.searchRidesByPickupLocation(null)), "null location");
        checkEquals("1;2;3;", rideIds(s.searchRidesByRiderName("Sam Sample")), "by name, once each, by ID");
        checkEquals("", rideIds(s.searchRidesByRiderName("Nobody")), "unknown name");
        checkEquals("", rideIds(s.searchRidesByRiderName(null)), "null name");
        checkEquals("1;4;", riderIds(s.getSharedRideParticipants(3)), "participants");
        checkEquals("", riderIds(s.getSharedRideParticipants(1)), "private ride has no participant list");
        checkEquals("", riderIds(s.getSharedRideParticipants(99)), "unknown ride");

        checkEquals("3;4;2;1;", rideIds(s.searchRidesByPickupTimeRange(
                at("01/10/2027 08:00"), at("01/10/2027 12:00"))), "range is inclusive, by time then ID");
        checkEquals("2;", rideIds(s.searchRidesByPickupTimeRange(
                at("01/10/2027 10:00"), at("01/10/2027 10:00"))), "single instant");
        checkEquals("", rideIds(s.searchRidesByPickupTimeRange(
                at("01/10/2027 08:01"), at("01/10/2027 09:59"))), "gap");
        checkEquals("", rideIds(s.searchRidesByPickupTimeRange(
                at("01/10/2027 12:00"), at("01/10/2027 08:00"))), "from after to");
        checkEquals("", rideIds(s.searchRidesByPickupTimeRange(null, at("01/10/2027 08:00"))), "null bound");

        RideSharingSystem full = loaded();
        LinkedList<IRide> all = full.searchRidesByPickupTimeRange(at("01/01/2000 00:00"), at("12/31/2099 23:59"));
        checkEquals(40, count(all), "wide range returns everything");
        for (int i = 1; i < count(all); i++) {
            int c = get(all, i - 1).getTimeSlot().getStart().compareTo(get(all, i).getTimeSlot().getStart());
            check(c < 0 || (c == 0 && get(all, i - 1).getRideId() < get(all, i).getRideId()), "time order " + i);
        }
        LinkedList<IRide> alpha = full.getAllRidesAlphabetically();
        for (int i = 1; i < count(alpha); i++) {
            int c = get(alpha, i - 1).getPickupLocation().compareTo(get(alpha, i).getPickupLocation());
            check(c < 0 || (c == 0 && get(alpha, i - 1).getRideId() < get(alpha, i).getRideId()), "name order " + i);
        }
    }

    private static void testAvailability() {
        RideSharingSystem s = small();
        s.schedulePrivateRide("A", "B", day("10:00", "11:00"), 1, 1);
        checkEquals("3;", driverIds(s.findAvailableDrivers(day("10:30", "11:30"), VehicleType.SEDAN)), "one busy");
        checkEquals("1;3;", driverIds(s.findAvailableDrivers(day("11:00", "12:00"), VehicleType.SEDAN)), "touching");
        checkEquals("1;3;", driverIds(s.findAvailableDrivers(day("09:00", "10:00"), VehicleType.SEDAN)), "before");
        checkEquals("2;", driverIds(s.findAvailableDrivers(day("10:00", "11:00"), VehicleType.VAN)), "other type");
        checkEquals("", driverIds(s.findAvailableDrivers(day("10:00", "11:00"), VehicleType.SUV)), "no such type");
        checkEquals("", driverIds(s.findAvailableDrivers(null, VehicleType.SEDAN)), "null slot");
        checkEquals("", driverIds(s.findAvailableDrivers(day("10:00", "11:00"), null)), "null type");
    }

    private static void testRemoveRider() {
        RideSharingSystem s = small();
        s.schedulePrivateRide("A", "B", day("08:00", "09:00"), 1, 1);                 // 1
        s.scheduleSharedRide("C", "D", day("10:00", "11:00"), new int[] {1, 2}, 1);   // 2
        s.scheduleSharedRide("E", "F", day("12:00", "13:00"), new int[] {1, 3}, 2);   // 3
        check(s.removeRider(1), "remove rider");
        check(!s.removeRider(1), "remove twice");
        checkEquals("2;3;", rideIds(s.getAllRidesAlphabetically()), "private ride cancelled, shared kept");
        checkEquals("2;", riderIds(s.getSharedRideParticipants(2)), "removed from shared ride");
        checkEquals("4;", riderIds(s.searchRidersByName("Sam Sample")), "namesake stays");
        checkEquals("2;", rideIds(s.searchDriverById(1).getSchedule().inOrder()), "driver schedule updated");
        check(s.removeRider(2), "remove last participant");
        checkEquals("3;", rideIds(s.getAllRidesAlphabetically()), "empty shared ride cancelled");
        check(s.searchDriverById(1).getSchedule().empty(), "driver freed");
        checkEquals(1, s.indexSize(IndexName.RIDES_BY_PICKUP_LOCATION), "location keys cleaned");
        checkEquals(1, s.indexSize(IndexName.RIDES_BY_PICKUP_TIME), "time keys cleaned");

        RideSharingSystem full = loaded();
        for (int id = 1; id <= 100; id++) {
            check(full.removeRider(id), "remove loaded rider " + id);
        }
        for (int i = 0; i < 3; i++) {
            checkEquals(0, full.indexSize(IndexName.values()[i]), "rider index empty");
            checkEquals(0, full.indexSize(IndexName.values()[6 + i]), "ride index empty");
        }
        LinkedList<IDriver> drivers = full.getAllDrivers();
        for (int i = 0; i < count(drivers); i++) {
            check(get(drivers, i).getSchedule().empty(), "driver schedule empty");
        }
    }

    private static void testRemoveDriver() {
        RideSharingSystem s = small();
        s.schedulePrivateRide("A", "B", day("08:00", "09:00"), 1, 1);
        s.scheduleSharedRide("C", "D", day("10:00", "11:00"), new int[] {1, 2}, 1);
        s.schedulePrivateRide("E", "F", day("12:00", "13:00"), 2, 2);
        check(s.removeDriver(1), "remove driver");
        check(!s.removeDriver(1), "remove twice");
        checkEquals("3;", rideIds(s.getAllRidesAlphabetically()), "all their rides cancelled");
        check(s.searchRiderById(1).getSchedule().empty(), "rider 1 freed");
        checkEquals("3;", rideIds(s.searchRiderById(2).getSchedule().inOrder()), "rider 2 keeps other ride");
        checkEquals("3;", driverIds(s.searchDriversByVehicleType(VehicleType.SEDAN)), "type index updated");
        check(s.addDriver(driver(1, "AAA0001", VehicleType.SEDAN)), "ID and plate free again");

        RideSharingSystem full = loaded();
        for (int id = 1; id <= 30; id++) {
            check(full.removeDriver(id), "remove loaded driver " + id);
        }
        for (int i = 3; i < 9; i++) {
            checkEquals(0, full.indexSize(IndexName.values()[i]), "driver and ride indexes empty");
        }
        LinkedList<IRider> riders = full.getAllRiders();
        for (int i = 0; i < count(riders); i++) {
            check(get(riders, i).getSchedule().empty(), "rider schedule empty");
        }
    }

    private static void testBstEdgeCases() {
        IBST<Integer, String> t = new BST<Integer, String>();
        check(t.empty() && t.size() == 0 && t.height() == 0, "new tree");
        check(!t.findKey(1) && !t.removeKey(1) && t.inOrder().empty(), "operations on empty tree");
        check(t.rangeSearch(1, 9).empty(), "range on empty tree");
        checkEquals(0, t.nbKeyComp(1), "comparisons on empty tree");

        int[] keys = {50, 30, 70, 20, 40, 60, 80, 65};
        for (int k : keys) {
            check(t.insert(k, "v" + k), "insert " + k);
        }
        check(!t.insert(50, "again"), "duplicate key");
        checkEquals(8, t.size(), "size");
        checkEquals(4, t.height(), "height");
        checkEquals(4, t.nbKeyComp(65), "comparisons to deepest");
        checkEquals(3, t.nbKeyComp(10), "comparisons for a missing key");
        checkEquals(3, count(t.rangeSearch(40, 60)), "inclusive range");
        checkEquals("v40", t.rangeSearch(40, 60).empty() ? null : get(t.rangeSearch(40, 60), 0), "range order");
        checkEquals(0, count(t.rangeSearch(41, 49)), "range between keys");
        checkEquals(8, count(t.rangeSearch(0, 100)), "range around all keys");

        check(t.removeKey(50), "remove root with two children");
        check(t.findKey(60) && "v60".equals(t.retrieve()), "successor keeps its data");
        check(t.findKey(65), "successor's child kept");
        check(t.removeKey(20), "remove leaf");
        check(t.removeKey(30), "remove node with one child");
        check(!t.removeKey(30), "remove again");
        checkEquals(5, t.size(), "size after removals");
        String order = "";
        LinkedList<String> values = t.inOrder();
        for (int i = 0; i < count(values); i++) {
            order += get(values, i) + " ";
        }
        checkEquals("v40 v60 v65 v70 v80 ", order, "in order");
        int[] rest = {60, 40, 65, 70, 80};
        for (int k : rest) {
            check(t.removeKey(k), "remove " + k);
        }
        check(t.empty() && t.size() == 0 && t.height() == 0, "empty again");
        check(t.insert(1, "one") && t.size() == 1 && t.height() == 1, "reuse after emptying");

        IBST<ITimeSlot, String> slots = new BST<ITimeSlot, String>();
        check(slots.insert(day("10:00", "11:00"), "a") && slots.insert(day("11:00", "12:00"), "b"), "touching keys");
        check(!slots.insert(day("10:59", "11:01"), "c"), "overlapping key rejected");
    }
}
