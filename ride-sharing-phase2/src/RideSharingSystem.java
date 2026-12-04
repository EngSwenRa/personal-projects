import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;

/**
 * The Ride-Sharing System (Phase 2).
 *
 * All data is stored in the nine BST indexes of Section 2.3 of the assignment.
 * An index is either a unique-key index (key -> object) or a non-unique-key
 * index (key -> inner BST of objects keyed by ID). The indexes only refer to
 * the objects; they never hold copies.
 *
 * This class must not print anything: all input and output is in Main.
 *
 * The file is split into sections. Each section fills only the
 * methods inside their own section (between the "===== NAME" markers).
 * Methods that are not written yet throw UnsupportedOperationException.
 */
public class RideSharingSystem implements IRideSharingSystem {

    // ===== Shared skeleton: the nine indexes (common to all sections) =====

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

    // ===== Shared skeleton: helpers for the non-unique-key indexes =====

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

    // ===== RAYAN: riders =====================================================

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
     * is cancelled. The cancelling is done by cancelRide (Member B), which removes a
     * ride from every index and schedule; it is not reimplemented here.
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

    // ===== END RAYAN =========================================================

    // ===== RIDES: drivers and tree statistics ===============================
    // TODO (Member C): loadDriversFromCSV, addDriver, searchDriverById,
    // searchDriversByVehicleType, getAllDrivers, removeDriver,
    // findAvailableDrivers, indexSize, indexHeight.

    @Override
    public int loadDriversFromCSV(String driversFilePath) {
        throw new UnsupportedOperationException("TODO Member C: loadDriversFromCSV");
    }

    @Override
    public boolean addDriver(IDriver driver) {
        throw new UnsupportedOperationException("TODO Member C: addDriver");
    }

    @Override
    public IDriver searchDriverById(int driverId) {
        throw new UnsupportedOperationException("TODO Member C: searchDriverById");
    }

    @Override
    public LinkedList<IDriver> searchDriversByVehicleType(VehicleType vehicleType) {
        throw new UnsupportedOperationException("TODO Member C: searchDriversByVehicleType");
    }

    @Override
    public LinkedList<IDriver> getAllDrivers() {
        throw new UnsupportedOperationException("TODO Member C: getAllDrivers");
    }

    @Override
    public boolean removeDriver(int driverId) {
        throw new UnsupportedOperationException("TODO Member C: removeDriver");
    }

    @Override
    public LinkedList<IDriver> findAvailableDrivers(ITimeSlot timeSlot, VehicleType vehicleType) {
        throw new UnsupportedOperationException("TODO Member C: findAvailableDrivers");
    }

    @Override
    public int indexSize(IndexName index) {
        throw new UnsupportedOperationException("TODO Member C: indexSize");
    }

    @Override
    public int indexHeight(IndexName index) {
        throw new UnsupportedOperationException("TODO Member C: indexHeight");
    }

    // ===== END RIDES ========================================================

    // ===== DRIVERS: rides ======================================================
    // TODO (Member B): loadRidesFromCSV, schedulePrivateRide, scheduleSharedRide,
    // cancelRide, searchRidesByPickupLocation, searchRidesByRiderName,
    // getSharedRideParticipants, getAllRidesAlphabetically,
    // searchRidesByPickupTimeRange.
    // Ride IDs come from nextRideId (1, 2, 3, ...; never reused).

    @Override
    public int loadRidesFromCSV(String ridesFilePath) {
        throw new UnsupportedOperationException("TODO Member B: loadRidesFromCSV");
    }

    @Override
    public int schedulePrivateRide(String pickupLocation, String dropoffLocation, ITimeSlot timeSlot,
            int riderId, int driverId) {
        throw new UnsupportedOperationException("TODO Member B: schedulePrivateRide");
    }

    @Override
    public int scheduleSharedRide(String pickupLocation, String dropoffLocation, ITimeSlot timeSlot,
            int[] riderIds, int driverId) {
        throw new UnsupportedOperationException("TODO Member B: scheduleSharedRide");
    }

    @Override
    public boolean cancelRide(int rideId) {
        throw new UnsupportedOperationException("TODO Member B: cancelRide");
    }

    @Override
    public LinkedList<IRide> searchRidesByPickupLocation(String pickupLocation) {
        throw new UnsupportedOperationException("TODO Member B: searchRidesByPickupLocation");
    }

    @Override
    public LinkedList<IRide> searchRidesByRiderName(String riderName) {
        throw new UnsupportedOperationException("TODO Member B: searchRidesByRiderName");
    }

    @Override
    public LinkedList<IRider> getSharedRideParticipants(int rideId) {
        throw new UnsupportedOperationException("TODO Member B: getSharedRideParticipants");
    }

    @Override
    public LinkedList<IRide> getAllRidesAlphabetically() {
        throw new UnsupportedOperationException("TODO Member B: getAllRidesAlphabetically");
    }

    @Override
    public LinkedList<IRide> searchRidesByPickupTimeRange(IDateTime from, IDateTime to) {
        throw new UnsupportedOperationException("TODO Member B: searchRidesByPickupTimeRange");
    }

    // ===== END DRIVERS =========================================================
}
