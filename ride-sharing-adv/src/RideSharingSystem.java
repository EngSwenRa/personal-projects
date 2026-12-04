import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;

/**
 * The Ride-Sharing System.
 *
 * All data is stored in nine BST indexes. An index is either a unique-key index
 * (key -> object) or a non-unique-key index (key -> inner BST of objects keyed
 * by ID). The indexes only refer to the objects; they never hold copies.
 *
 * This class never prints anything: all input and output is in Main.
 */
public class RideSharingSystem implements IRideSharingSystem {

    // ===== The nine indexes ==================================================

    // Riders
    private IBST<Integer, IRider> ridersById;
    private IBST<String, IBST<Integer, IRider>> ridersByName;
    private IBST<String, IBST<Integer, IRider>> ridersByCity;

    // Drivers
    private IBST<Integer, IDriver> driversById;
    private IBST<String, IDriver> driversByPlate;
    private IBST<VehicleType, IBST<Integer, IDriver>> driversByType;

    // Rides
    private IBST<Integer, IRide> ridesById;
    private IBST<String, IBST<Integer, IRide>> ridesByPickupLoc;
    private IBST<IDateTime, IBST<Integer, IRide>> ridesByPickupTime;

    /** The ID given to the next ride that is scheduled successfully (1, 2, 3, ...; never reused). */
    private int nextRideId;

    /** Creates an empty system with the nine empty indexes. */
    public RideSharingSystem() {
        ridersById = new BST<Integer, IRider>();
        ridersByName = new BST<String, IBST<Integer, IRider>>();
        ridersByCity = new BST<String, IBST<Integer, IRider>>();

        driversById = new BST<Integer, IDriver>();
        driversByPlate = new BST<String, IDriver>();
        driversByType = new BST<VehicleType, IBST<Integer, IDriver>>();

        ridesById = new BST<Integer, IRide>();
        ridesByPickupLoc = new BST<String, IBST<Integer, IRide>>();
        ridesByPickupTime = new BST<IDateTime, IBST<Integer, IRide>>();

        nextRideId = 1;
    }

    // ===== Helpers for the non-unique-key indexes ============================

    /**
     * Inserts id -> item into the inner BST stored under key, creating the inner
     * BST first if the key is not in the outer BST yet. O(h) for the outer BST
     * plus O(h') for the inner one.
     * Returns false (no change) if the inner BST already holds this id.
     */
    private static <K extends Comparable<K>, T> boolean insertNested(
            IBST<K, IBST<Integer, T>> index, K key, int id, T item) {
        if (index.findKey(key)) {
            // The key exists: add the item to its inner BST.
            return index.retrieve().insert(id, item);
        }
        // New key: create an inner BST holding the item and put it in the outer BST.
        IBST<Integer, T> inner = new BST<Integer, T>();
        inner.insert(id, item);
        index.insert(key, inner);
        return true;
    }

    /**
     * Removes id from the inner BST stored under key. If this leaves the inner BST
     * empty, the key is also removed from the outer BST.
     * Returns false if the key or the id is not in the index.
     */
    private static <K extends Comparable<K>, T> boolean removeNested(
            IBST<K, IBST<Integer, T>> index, K key, int id) {
        if (!index.findKey(key)) {
            return false;
        }
        IBST<Integer, T> inner = index.retrieve();
        if (!inner.removeKey(id)) {
            return false;
        }
        if (inner.empty()) {
            index.removeKey(key);
        }
        return true;
    }

    /** Concatenates the in-order contents of each inner BST, keeping the order of the groups. O(g + k). */
    private static <T> LinkedList<T> flatten(LinkedList<IBST<Integer, T>> groups) {
        LinkedList<T> out = new LinkedList<T>();
        if (groups.empty()) {
            return out;
        }
        groups.findFirst();
        while (true) {
            appendAll(out, groups.retrieve().inOrder());
            if (groups.last()) {
                break;
            }
            groups.findNext();
        }
        return out;
    }

    /**
     * Appends every element of source to target. LinkedList.insert adds after the
     * current node and moves to it, so target must only ever be filled this way:
     * its current node then stays the last one.
     */
    private static <T> void appendAll(LinkedList<T> target, LinkedList<T> source) {
        if (source.empty()) {
            return;
        }
        source.findFirst();
        while (true) {
            target.insert(source.retrieve());
            if (source.last()) {
                break;
            }
            source.findNext();
        }
    }

    // ===== Riders ============================================================

    /**
     * Loads riders from a CSV file. Line format: id,fullName,email,phone,homeCity.
     * Lines that cannot be parsed or added (wrong number of fields, bad ID or phone,
     * duplicate ID) are skipped. Returns the number of riders added, or -1 if the
     * file cannot be opened.
     */
    @Override
    public int loadRidersFromCSV(String ridersFilePath) {
        Scanner file;
        try {
            file = new Scanner(new File(ridersFilePath));
        } catch (FileNotFoundException e) {
            return -1;
        }
        int added = 0;
        while (file.hasNextLine()) {
            String[] f = file.nextLine().split(",");
            try {
                // Rider constructor order is (id, name, email, phone, homeCity)
                Rider rider = new Rider(Integer.parseInt(f[0].trim()), f[1].trim(), f[2].trim(),
                        f[3].trim(), f[4].trim());
                if (addRider(rider)) {
                    added++;
                }
            } catch (Exception e) {
                // Bad line: skip it
            }
        }
        file.close();
        return added;
    }

    /**
     * Adds a rider to the three rider indexes. The ID is checked first, so a
     * rejected rider is not left in any index. Returns false if the rider is null
     * or a rider with the same ID already exists.
     */
    @Override
    public boolean addRider(IRider rider) {
        if (rider == null || ridersById.findKey(rider.getId())) {
            return false;
        }
        ridersById.insert(rider.getId(), rider);
        insertNested(ridersByName, rider.getName(), rider.getId(), rider);
        insertNested(ridersByCity, rider.getHomeCity(), rider.getId(), rider);
        return true;
    }

    /** Returns the rider with this ID, or null if not found. */
    @Override
    public IRider searchRiderById(int riderId) {
        if (ridersById.findKey(riderId)) {
            return ridersById.retrieve();
        }
        return null;
    }

    /** Returns the riders whose full name matches exactly, sorted by ID (empty list if none). */
    @Override
    public LinkedList<IRider> searchRidersByName(String fullName) {
        if (ridersByName.findKey(fullName)) {
            return ridersByName.retrieve().inOrder();
        }
        return new LinkedList<IRider>();
    }

    /** Returns the riders from this home city, sorted by ID (empty list if none). */
    @Override
    public LinkedList<IRider> searchRidersByHomeCity(String homeCity) {
        if (ridersByCity.findKey(homeCity)) {
            return ridersByCity.retrieve().inOrder();
        }
        return new LinkedList<IRider>();
    }

    /** Returns all riders sorted by ID, using one in-order traversal (no sorting). */
    @Override
    public LinkedList<IRider> getAllRiders() {
        return ridersById.inOrder();
    }

    /**
     * Removes a rider and cascades to their rides: private rides are cancelled, the
     * rider is removed from their shared rides, and a shared ride left with no riders
     * is cancelled. Cancelling is done by cancelRide, which removes a ride from every
     * index and schedule.
     * Returns false if there is no rider with this ID.
     */
    @Override
    public boolean removeRider(int riderId) {
        IRider rider = searchRiderById(riderId);
        if (rider == null) {
            return false;
        }

        // Work on a snapshot of the schedule, because the schedule BST changes below.
        LinkedList<IRide> rides = rider.getSchedule().inOrder();
        if (!rides.empty()) {
            rides.findFirst();
            while (true) {
                IRide ride = rides.retrieve();
                if (ride instanceof ISharedRide) {
                    ISharedRide shared = (ISharedRide) ride;
                    shared.removeParticipantById(riderId);
                    rider.getSchedule().removeKey(ride.getTimeSlot());
                    if (shared.isEmpty()) {
                        cancelRide(ride.getRideId());   // nobody left on the ride
                    }
                } else {
                    cancelRide(ride.getRideId());       // private ride of this rider
                }
                if (rides.last()) {
                    break;
                }
                rides.findNext();
            }
        }

        // Finally remove the rider from the three rider indexes.
        ridersById.removeKey(riderId);
        removeNested(ridersByName, rider.getName(), riderId);
        removeNested(ridersByCity, rider.getHomeCity(), riderId);
        return true;
    }

    /** Number of nodes visited when the rider-ID index is searched for this ID. */
    @Override
    public int nbKeyCompRiderById(int riderId) {
        return ridersById.nbKeyComp(riderId);
    }

    // ===== Drivers ===========================================================

    /**
     * Loads drivers from a CSV file. Line format: id,fullName,phone,vehiclePlate,vehicleType.
     * Lines that cannot be parsed or added are skipped. Returns the number of drivers
     * added, or -1 if the file cannot be opened.
     */
    @Override
    public int loadDriversFromCSV(String driversFilePath) {
        Scanner file;
        try {
            file = new Scanner(new File(driversFilePath));
        } catch (FileNotFoundException e) {
            return -1;
        }
        int added = 0;
        while (file.hasNextLine()) {
            String[] f = file.nextLine().split(",");
            if (f.length != 5) {
                continue;
            }
            try {
                Driver driver = new Driver(Integer.parseInt(f[0].trim()), f[1].trim(), f[2].trim(),
                        f[3].trim(), VehicleType.valueOf(f[4].trim()));
                if (addDriver(driver)) {
                    added++;
                }
            } catch (IllegalArgumentException e) {
                // Bad number, phone, plate or vehicle type: skip the line
            }
        }
        file.close();
        return added;
    }

    /**
     * Adds a driver to the three driver indexes. The ID and the plate are both checked
     * before anything is inserted, so a rejected driver is not left in any index.
     */
    @Override
    public boolean addDriver(IDriver driver) {
        if (driver == null || driver.getVehiclePlate() == null || driver.getVehicleType() == null) {
            return false;
        }
        if (driversById.findKey(driver.getId()) || driversByPlate.findKey(driver.getVehiclePlate())) {
            return false;
        }
        driversById.insert(driver.getId(), driver);
        driversByPlate.insert(driver.getVehiclePlate(), driver);
        insertNested(driversByType, driver.getVehicleType(), driver.getId(), driver);
        return true;
    }

    /** Returns the driver with this ID, or null if not found. */
    @Override
    public IDriver searchDriverById(int driverId) {
        if (driversById.findKey(driverId)) {
            return driversById.retrieve();
        }
        return null;
    }

    /** Returns the drivers of this vehicle type, sorted by ID (empty list if none). */
    @Override
    public LinkedList<IDriver> searchDriversByVehicleType(VehicleType vehicleType) {
        if (vehicleType != null && driversByType.findKey(vehicleType)) {
            return driversByType.retrieve().inOrder();
        }
        return new LinkedList<IDriver>();
    }

    /** Returns all drivers sorted by ID. */
    @Override
    public LinkedList<IDriver> getAllDrivers() {
        return driversById.inOrder();
    }

    /**
     * Removes a driver and cancels all of their rides.
     * Returns false if there is no driver with this ID.
     */
    @Override
    public boolean removeDriver(int driverId) {
        IDriver driver = searchDriverById(driverId);
        if (driver == null) {
            return false;
        }

        // Work on a snapshot of the schedule, because cancelRide changes the schedule BST.
        LinkedList<IRide> rides = driver.getSchedule().inOrder();
        if (!rides.empty()) {
            rides.findFirst();
            while (true) {
                cancelRide(rides.retrieve().getRideId());
                if (rides.last()) {
                    break;
                }
                rides.findNext();
            }
        }

        driversById.removeKey(driverId);
        driversByPlate.removeKey(driver.getVehiclePlate());
        removeNested(driversByType, driver.getVehicleType(), driverId);
        return true;
    }

    /**
     * Returns the drivers of this vehicle type who have no ride overlapping the time
     * slot, sorted by ID. A null argument gives an empty list.
     */
    @Override
    public LinkedList<IDriver> findAvailableDrivers(ITimeSlot timeSlot, VehicleType vehicleType) {
        LinkedList<IDriver> available = new LinkedList<IDriver>();
        if (timeSlot == null) {
            return available;
        }
        LinkedList<IDriver> drivers = searchDriversByVehicleType(vehicleType);
        if (drivers.empty()) {
            return available;
        }
        drivers.findFirst();
        while (true) {
            IDriver driver = drivers.retrieve();
            // Overlapping slots compare as equal, so findKey detects any conflict.
            if (!driver.getSchedule().findKey(timeSlot)) {
                available.insert(driver);
            }
            if (drivers.last()) {
                break;
            }
            drivers.findNext();
        }
        return available;
    }

    // ===== Index statistics ==================================================

    /** Returns the BST behind an index name; throws IllegalArgumentException for null. */
    private IBST<?, ?> indexFor(IndexName index) {
        if (index == null) {
            throw new IllegalArgumentException("Index name is required");
        }
        switch (index) {
            case RIDERS_BY_ID:
                return ridersById;
            case RIDERS_BY_NAME:
                return ridersByName;
            case RIDERS_BY_HOME_CITY:
                return ridersByCity;
            case DRIVERS_BY_ID:
                return driversById;
            case DRIVERS_BY_PLATE:
                return driversByPlate;
            case DRIVERS_BY_VEHICLE_TYPE:
                return driversByType;
            case RIDES_BY_ID:
                return ridesById;
            case RIDES_BY_PICKUP_LOCATION:
                return ridesByPickupLoc;
            case RIDES_BY_PICKUP_TIME:
                return ridesByPickupTime;
            default:
                throw new IllegalArgumentException("Unknown index: " + index);
        }
    }

    /** Number of keys in the index (the outer BST for a nested index). */
    @Override
    public int indexSize(IndexName index) {
        return indexFor(index).size();
    }

    /** Height of the index (the outer BST for a nested index). */
    @Override
    public int indexHeight(IndexName index) {
        return indexFor(index).height();
    }

    // ===== Rides =============================================================

    /**
     * Loads rides from a CSV file, scheduling them in file order. Line format:
     * TYPE,pickup,start,end,dropoff,driverId,riderId[;riderId...] where TYPE is PRIVATE
     * (exactly one rider) or SHARED, and start and end are MM/DD/YYYY HH:MM.
     * Lines that cannot be parsed or scheduled are skipped. Returns the number of rides
     * added, or -1 if the file cannot be opened.
     */
    @Override
    public int loadRidesFromCSV(String ridesFilePath) {
        Scanner file;
        try {
            file = new Scanner(new File(ridesFilePath));
        } catch (FileNotFoundException e) {
            return -1;
        }
        int added = 0;
        while (file.hasNextLine()) {
            if (loadRideLine(file.nextLine()) != -1) {
                added++;
            }
        }
        file.close();
        return added;
    }

    /** Schedules the ride described by one CSV line; returns its ID, or -1 if the line is rejected. */
    private int loadRideLine(String line) {
        String[] f = line.split(",");
        if (f.length != 7) {
            return -1;
        }
        try {
            String type = f[0].trim();
            String pickup = f[1].trim();
            ITimeSlot slot = new TimeSlot(DateTime.parse(f[2]), DateTime.parse(f[3]));
            String dropoff = f[4].trim();
            int driverId = Integer.parseInt(f[5].trim());
            String[] parts = f[6].split(";");
            int[] riderIds = new int[parts.length];
            for (int i = 0; i < parts.length; i++) {
                riderIds[i] = Integer.parseInt(parts[i].trim());
            }
            if (pickup.isEmpty() || dropoff.isEmpty()) {
                return -1;
            }
            if (type.equals("PRIVATE") && riderIds.length == 1) {
                return schedulePrivateRide(pickup, dropoff, slot, riderIds[0], driverId);
            }
            if (type.equals("SHARED")) {
                return scheduleSharedRide(pickup, dropoff, slot, riderIds, driverId);
            }
            return -1;
        } catch (RuntimeException e) {
            // Bad number, date or time slot (DateTime.parse can throw several kinds)
            return -1;
        }
    }

    /**
     * Schedules a ride for one rider. Fails with -1, changing nothing, if an argument is
     * null, the rider or driver does not exist, or either of them is busy during the slot.
     */
    @Override
    public int schedulePrivateRide(String pickupLocation, String dropoffLocation, ITimeSlot timeSlot,
            int riderId, int driverId) {
        if (pickupLocation == null || dropoffLocation == null || timeSlot == null) {
            return -1;
        }
        IRider rider = searchRiderById(riderId);
        IDriver driver = searchDriverById(driverId);
        if (rider == null || driver == null
                || rider.getSchedule().findKey(timeSlot) || driver.getSchedule().findKey(timeSlot)) {
            return -1;
        }
        IRide ride = new PrivateRide(nextRideId, pickupLocation, dropoffLocation, timeSlot, driver, rider);
        rider.getSchedule().insert(timeSlot, ride);
        register(ride);
        return nextRideId++;
    }

    /**
     * Schedules a ride for two or more different riders. Every rider and the driver are
     * checked before anything changes; on any failure the result is -1.
     */
    @Override
    public int scheduleSharedRide(String pickupLocation, String dropoffLocation, ITimeSlot timeSlot,
            int[] riderIds, int driverId) {
        if (pickupLocation == null || dropoffLocation == null || timeSlot == null
                || riderIds == null || riderIds.length < 2) {
            return -1;
        }
        IDriver driver = searchDriverById(driverId);
        if (driver == null || driver.getSchedule().findKey(timeSlot)) {
            return -1;
        }

        // Validate all riders first; the temporary BST also detects repeated IDs.
        IBST<Integer, IRider> riders = new BST<Integer, IRider>();
        for (int i = 0; i < riderIds.length; i++) {
            IRider rider = searchRiderById(riderIds[i]);
            if (rider == null || rider.getSchedule().findKey(timeSlot)
                    || !riders.insert(riderIds[i], rider)) {
                return -1;
            }
        }

        // All checks passed: build the ride and add it to every schedule.
        ISharedRide ride = new SharedRide(nextRideId, pickupLocation, dropoffLocation, timeSlot, driver);
        for (int i = 0; i < riderIds.length; i++) {
            IRider rider = searchRiderById(riderIds[i]);
            ride.addParticipant(rider);
            rider.getSchedule().insert(timeSlot, ride);
        }
        register(ride);
        return nextRideId++;
    }

    /** Adds a new ride to the driver's schedule and to the three ride indexes. */
    private void register(IRide ride) {
        ride.getDriver().getSchedule().insert(ride.getTimeSlot(), ride);
        ridesById.insert(ride.getRideId(), ride);
        insertNested(ridesByPickupLoc, ride.getPickupLocation(), ride.getRideId(), ride);
        insertNested(ridesByPickupTime, ride.getTimeSlot().getStart(), ride.getRideId(), ride);
    }

    /**
     * Removes a ride from the three ride indexes and from the schedules of its driver
     * and riders. Returns false if there is no ride with this ID.
     */
    @Override
    public boolean cancelRide(int rideId) {
        if (!ridesById.findKey(rideId)) {
            return false;
        }
        IRide ride = ridesById.retrieve();
        ridesById.removeKey(rideId);
        removeNested(ridesByPickupLoc, ride.getPickupLocation(), rideId);
        removeNested(ridesByPickupTime, ride.getTimeSlot().getStart(), rideId);
        unschedule(ride.getDriver(), ride);
        if (ride instanceof IPrivateRide) {
            unschedule(((IPrivateRide) ride).getRider(), ride);
        } else if (ride instanceof ISharedRide) {
            LinkedList<IRider> riders = ((ISharedRide) ride).getParticipants();
            if (!riders.empty()) {
                riders.findFirst();
                while (true) {
                    unschedule(riders.retrieve(), ride);
                    if (riders.last()) {
                        break;
                    }
                    riders.findNext();
                }
            }
        }
        return true;
    }

    /** Removes the ride from the person's schedule, but only if the entry found is that very ride. */
    private static void unschedule(IPerson person, IRide ride) {
        IBST<ITimeSlot, IRide> schedule = person.getSchedule();
        if (schedule.findKey(ride.getTimeSlot()) && schedule.retrieve() == ride) {
            schedule.removeKey(ride.getTimeSlot());
        }
    }

    /** Returns the rides from this pickup location (exact match), sorted by ride ID. */
    @Override
    public LinkedList<IRide> searchRidesByPickupLocation(String pickupLocation) {
        if (pickupLocation != null && ridesByPickupLoc.findKey(pickupLocation)) {
            return ridesByPickupLoc.retrieve().inOrder();
        }
        return new LinkedList<IRide>();
    }

    /** Returns the rides of every rider with this full name, each ride once, sorted by ride ID. */
    @Override
    public LinkedList<IRide> searchRidesByRiderName(String riderName) {
        // A temporary BST keyed by ride ID removes repeats and gives the ID order.
        IBST<Integer, IRide> found = new BST<Integer, IRide>();
        if (riderName == null) {
            return found.inOrder();
        }
        LinkedList<IRider> riders = searchRidersByName(riderName);
        if (!riders.empty()) {
            riders.findFirst();
            while (true) {
                LinkedList<IRide> rides = riders.retrieve().getSchedule().inOrder();
                if (!rides.empty()) {
                    rides.findFirst();
                    while (true) {
                        found.insert(rides.retrieve().getRideId(), rides.retrieve());
                        if (rides.last()) {
                            break;
                        }
                        rides.findNext();
                    }
                }
                if (riders.last()) {
                    break;
                }
                riders.findNext();
            }
        }
        return found.inOrder();
    }

    /** Returns the participants of a shared ride sorted by rider ID; empty if there is no such shared ride. */
    @Override
    public LinkedList<IRider> getSharedRideParticipants(int rideId) {
        if (ridesById.findKey(rideId) && ridesById.retrieve() instanceof ISharedRide) {
            return ((ISharedRide) ridesById.retrieve()).getParticipants();
        }
        return new LinkedList<IRider>();
    }

    /** Returns all rides ordered by pickup location, then ride ID. */
    @Override
    public LinkedList<IRide> getAllRidesAlphabetically() {
        return flatten(ridesByPickupLoc.inOrder());
    }

    /**
     * Returns the rides with from <= pickup date/time <= to, ordered by pickup date/time,
     * then ride ID. Empty if an argument is null or from is later than to.
     */
    @Override
    public LinkedList<IRide> searchRidesByPickupTimeRange(IDateTime from, IDateTime to) {
        if (from == null || to == null || from.compareTo(to) > 0) {
            return new LinkedList<IRide>();
        }
        return flatten(ridesByPickupTime.rangeSearch(from, to));
    }
}
