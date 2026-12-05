import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;

/**
 * The main class of the ride-sharing system.
 *
 * It owns the three collections (riders, drivers, rides) and enforces every
 * system-wide rule: unique emails and plates, existence checks, no schedule
 * conflicts, and cascade deletion when a rider or driver is removed.
 *
 * Every ride is stored in three places at once:
 *   1) the RideList (all rides, sorted by pickup location),
 *   2) the driver's ride history,
 *   3) the ride history of each rider on it.
 * Scheduling adds it to all three; deleting removes it from all three.
 */
public class RideSharingSystem implements IRideSharingSystem {
    private RiderList riders;   // all riders, sorted by ID
    private DriverList drivers; // all drivers, sorted by ID
    private RideList rides;     // all rides, sorted by pickup location

    /** Creates an empty system. */
    public RideSharingSystem() {
        riders = new RiderList();
        drivers = new DriverList();
        rides = new RideList();
    }

    // =====================================================================
    // Loading from CSV files
    // =====================================================================

    /**
     * Loads riders from a CSV file. Expected line format:
     *   id,fullName,email,phone,homeCity
     * Invalid or duplicate lines are skipped silently (inner try/catch).
     * Returns false only if the file cannot be opened.
     */
    public boolean loadRidersFromCSV(String ridersFilePath) {
        try {
            Scanner file = new Scanner(new File(ridersFilePath));
            while (file.hasNextLine()) {
                String[] f = file.nextLine().split(",");
                try {
                    // Rider constructor order is (email, homeCity, id, phone, name)
                	addRider(new Rider(f[2], f[4], Integer.parseInt(f[0]), f[3], f[1]));
                } catch (Exception e) {
                    // Bad line (wrong number of fields, bad ID/phone, ...): skip it
                }
            }
            file.close();
            return true;
        } catch (FileNotFoundException e) {
            return false;
        }
    }

    /**
     * Loads drivers from a CSV file. Expected line format:
     *   id,fullName,phone,vehiclePlate,vehicleType
     * Invalid or duplicate lines are skipped silently.
     * Returns false only if the file cannot be opened.
     */
    public boolean loadDriversFromCSV(String driversFilePath) {
        try {
            Scanner file = new Scanner(new File(driversFilePath));
            while (file.hasNextLine()) {
                String[] f = file.nextLine().split(",");
                try {
                    // valueOf throws if the text is not one of the enum names
                    VehicleType type = VehicleType.valueOf(f[4]);
                    addDriver(new Driver(Integer.parseInt(f[0]), f[1], f[2], f[3], type));
                } catch (Exception e) {
                    // Bad line (unknown type, bad plate, ...): skip it
                }
            }
            file.close();
            return true;
        } catch (FileNotFoundException e) {
            return false;
        }
    }

    /**
     * Loads rides from a CSV file. Expected line format:
     *   type,pickupLocation,pickupTime,dropoffTime,dropoffLocation,driverId,riderIds
     * where type is PRIVATE or SHARED and riderIds are separated by ';'.
     * Each line goes through schedulePrivateRide / scheduleSharedRide, so all the
     * existence and conflict rules are applied; lines that break them are skipped.
     * Riders and drivers must therefore be loaded first.
     * Returns false only if the file cannot be opened.
     */
    public boolean loadRidesFromCSV(String ridesFilePath) {
        try {
            Scanner file = new Scanner(new File(ridesFilePath));
            while (file.hasNextLine()) {
                String[] f = file.nextLine().split(",");
                try {
                    IDateTime pickupTime = DateTime.parse(f[2]);
                    IDateTime dropoffTime = DateTime.parse(f[3]);
                    int driverId = Integer.parseInt(f[5]);
                    String[] ids = f[6].split(";"); // rider IDs of this ride
                    if (f[0].equals("PRIVATE")) {
                        // A private ride uses only the first rider ID
                        int riderId = Integer.parseInt(ids[0]);
                        schedulePrivateRide(f[1], pickupTime, dropoffTime, f[4],
                                            riderId, driverId);
                    } else {
                        // Shared ride: convert every ID from text to int
                        int[] riderIds = new int[ids.length];
                        for (int i = 0; i < ids.length; i++)
                            riderIds[i] = Integer.parseInt(ids[i]);
                        scheduleSharedRide(f[1], pickupTime, dropoffTime, f[4],
                                           riderIds, driverId);
                    }
                } catch (Exception e) {
                    // Bad line (bad date, bad number, missing field): skip it
                }
            }
            file.close();
            return true;
        } catch (FileNotFoundException e) {
            return false;
        }
    }

    // =====================================================================
    // Adding riders and drivers
    // =====================================================================

    /**
     * Adds a rider. The email must be unique (checked here);
     * the ID uniqueness check is done inside RiderList.add.
     */
    public boolean addRider(IRider rider) {
        if (rider == null)
            return false;
        if (riders.findByEmail(rider.getEmail()) != null)
            return false; // email already used
        return riders.add(rider);
    }

    /**
     * Adds a driver. The plate must be unique (checked here and again in
     * DriverList.add, which also checks the ID).
     */
    public boolean addDriver(IDriver driver) {
        if (driver == null)
            return false;
        if (drivers.findByVehiclePlate(driver.getVehiclePlate()) != null)
            return false; // plate already used
        return drivers.add(driver);
    }

    // =====================================================================
    // Search methods: each one simply forwards the call to the right list
    // =====================================================================

    /** Returns the rider with this ID, or null if not found. */
    public IRider searchRiderById(int riderId) {
        return riders.findById(riderId);
    }

    /** Returns the rider with this email, or null if not found. */
    public IRider searchRiderByEmail(String email) {
        return riders.findByEmail(email);
    }

    /** Returns every rider with this exact full name. */
    public LinkedList<IRider> searchRidersByName(String fullName) {
        return riders.findByName(fullName);
    }

    /** Returns every rider from this home city. */
    public LinkedList<IRider> searchRidersByHomeCity(String homeCity) {
        return riders.findByHomeCity(homeCity);
    }

    /** Returns all riders, in ID order. */
    public LinkedList<IRider> getAllRiders() {
        return riders.getAll();
    }

    /** Returns the driver with this ID, or null if not found. */
    public IDriver searchDriverById(int driverId) {
        return drivers.findById(driverId);
    }

    /** Returns the driver with this vehicle plate, or null if not found. */
    public IDriver searchDriverByVehiclePlate(String vehiclePlate) {
        return drivers.findByVehiclePlate(vehiclePlate);
    }

    /** Returns every driver with this vehicle type. */
    public LinkedList<IDriver> searchDriversByVehicleType(VehicleType vehicleType) {
        return drivers.findByVehicleType(vehicleType);
    }

    /** Returns all drivers, in ID order. */
    public LinkedList<IDriver> getAllDrivers() {
        return drivers.getAll();
    }

    /** Returns every ride that starts at this pickup location (ignoring case). */
    public LinkedList<IRide> searchRidesByPickupLocation(String pickupLocation) {
        return rides.findByPickupLocation(pickupLocation);
    }

    /** Returns every ride (private or shared) that includes a rider with this full name. */
    public LinkedList<IRide> searchRidesByRiderName(String riderName) {
        return rides.findByRiderName(riderName);
    }

    /** Returns all rides, ordered alphabetically by pickup location. */
    public LinkedList<IRide> getAllRidesAlphabetically() {
        return rides.getAllAlphabetically();
    }

    /**
     * Returns the riders of every shared ride that starts at this pickup location.
     * Private rides at the same location are ignored (copyRiders skips them).
     * A rider who is on several matching shared rides appears only once (addIfNew).
     */
    public LinkedList<IRider> getSharedRideParticipants(String pickupLocation) {
        LinkedList<IRider> result = new LinkedList<IRider>();
        LinkedList<IRide> found = rides.findByPickupLocation(pickupLocation);
        if (found.empty())
            return result;
        found.findFirst();
        while (!found.last()) {
            copyRiders(found.retrieve(), result);
            found.findNext();
        }
        copyRiders(found.retrieve(), result); // last ride (not covered by the loop)
        return result;
    }

    // =====================================================================
    // Scheduling rides
    // =====================================================================

    /**
     * Schedules a private ride for one rider with one driver.
     * All checks are done BEFORE anything is created, so a failed call
     * leaves the system unchanged. Fails if:
     *   - pickup time is not strictly before drop-off time,
     *   - the rider or the driver does not exist,
     *   - the rider or the driver already has a ride that overlaps this time.
     */
    public boolean schedulePrivateRide(String pickupLocation, IDateTime pickupTime,
                                       IDateTime dropoffTime, String dropoffLocation,
                                       int riderId, int driverId) {
        if (pickupTime.compareTo(dropoffTime) >= 0)
            return false; // times are in the wrong order (or equal)
        IRider rider = riders.findById(riderId);
        IDriver driver = drivers.findById(driverId);
        if (rider == null || driver == null)
            return false;
        if (hasConflict(rider, pickupTime, dropoffTime))
            return false;
        if (hasConflict(driver, pickupTime, dropoffTime))
            return false;

        // All checks passed: create the ride and store it in all three places
        IRide ride = new PrivateRide(pickupLocation, pickupTime, dropoffTime, dropoffLocation,
                                     driver, rider);
        rides.addRide(ride);
        rider.getRideHistory().insert(ride);
        driver.getRideHistory().insert(ride);
        return true;
    }

    /**
     * Schedules a shared ride for several riders with one driver.
     * Fails (and changes nothing) if:
     *   - pickup time is not strictly before drop-off time,
     *   - fewer than 2 riders are given,
     *   - the driver does not exist or is busy at that time,
     *   - any rider does not exist, is busy, or appears twice in riderIds.
     */
    public boolean scheduleSharedRide(String pickupLocation, IDateTime pickupTime,
                                      IDateTime dropoffTime, String dropoffLocation,
                                      int[] riderIds, int driverId) {
        if (pickupTime.compareTo(dropoffTime) >= 0)
            return false;
        if (riderIds.length < 2)
            return false; // a shared ride needs at least two riders
        IDriver driver = drivers.findById(driverId);
        if (driver == null || hasConflict(driver, pickupTime, dropoffTime))
            return false;
        // Look up every rider and validate them one by one
        IRider[] list = new IRider[riderIds.length];
        for (int i = 0; i < riderIds.length; i++) {
            list[i] = riders.findById(riderIds[i]);
            if (list[i] == null || hasConflict(list[i], pickupTime, dropoffTime))
                return false;
            // Duplicate check: compare this ID with every earlier ID in the array
            for (int j = 0; j < i; j++)
                if (riderIds[j] == riderIds[i])
                    return false;
        }

        // All checks passed: build the ride, then store it in all three places
        SharedRide ride = new SharedRide(pickupLocation, pickupTime, dropoffTime,
                                         dropoffLocation, driver);
        for (int i = 0; i < list.length; i++) {
            ride.addParticipant(list[i]);
            list[i].getRideHistory().insert(ride);
        }
        rides.addRide(ride);
        driver.getRideHistory().insert(ride);
        return true;
    }

    // =====================================================================
    // Removing riders and drivers (cascade deletion)
    // =====================================================================

    /**
     * Removes a rider and cleans up their rides:
     *   - a private ride is deleted completely,
     *   - in a shared ride the rider is only taken off the participant list;
     *     the ride is deleted only if nobody is left on it.
     * Each pass of the loop removes the first ride from the rider's history,
     * so the history shrinks until it is empty (no need to iterate over it).
     */
    public boolean removeRider(int riderId) {
        IRider rider = riders.findById(riderId);
        if (rider == null)
            return false;
        LinkedList<IRide> h = rider.getRideHistory();
        while (!h.empty()) {
            h.findFirst();
            IRide ride = h.retrieve();
            if (ride instanceof ISharedRide) {
                ISharedRide shared = (ISharedRide) ride;
                shared.removeParticipantById(riderId);
                removeFromHistory(rider, ride);
                if (shared.isEmpty())
                    deleteRide(ride); // last participant left: drop the whole ride
            } else {
                deleteRide(ride); // also removes it from this rider's history
            }
        }
        return riders.removeById(riderId);
    }

    /**
     * Removes a driver and deletes every ride assigned to them (private or shared).
     * deleteRide removes the ride from the driver's history, so the loop always
     * takes the first remaining ride until the history is empty.
     */
    public boolean removeDriver(int driverId) {
        IDriver driver = drivers.findById(driverId);
        if (driver == null)
            return false;
        LinkedList<IRide> h = driver.getRideHistory();
        while (!h.empty()) {
            h.findFirst();
            deleteRide(h.retrieve());
        }
        return drivers.removeById(driverId);
    }

    // =====================================================================
    // Private helpers
    // =====================================================================

    /**
     * True if any ride in this person's history overlaps [pickup, dropoff).
     * Works for both riders and drivers because both are IPerson.
     */
    private boolean hasConflict(IPerson person, IDateTime pickup, IDateTime dropoff) {
        LinkedList<IRide> h = person.getRideHistory();
        if (h.empty())
            return false;
        h.findFirst();
        while (!h.last()) {
            if (overlaps(h.retrieve(), pickup, dropoff))
                return true;
            h.findNext();
        }
        return overlaps(h.retrieve(), pickup, dropoff); // check the last ride
    }

    /**
     * Two time intervals overlap when each one starts before the other ends:
     *   newPickup < existingDropoff  AND  existingPickup < newDropoff.
     * The comparisons are strict, so a ride ending at 10:00 and another
     * starting at 10:00 do NOT conflict.
     */
    private boolean overlaps(IRide ride, IDateTime pickup, IDateTime dropoff) {
        return pickup.compareTo(ride.getDropoffTime()) < 0
                && ride.getPickupTime().compareTo(dropoff) < 0;
    }

    /**
     * Deletes a ride from everywhere it is stored:
     * the RideList, the driver's history, and the history of every rider on it.
     */
    private void deleteRide(IRide ride) {
        rides.removeRideById(ride.getRideId());
        removeFromHistory(ride.getDriver(), ride);
        if (ride instanceof IPrivateRide) {
            IPrivateRide privateRide = (IPrivateRide) ride;
            removeFromHistory(privateRide.getRider(), ride);
        } else {
            // Shared ride: remove it from each remaining participant's history
            ISharedRide sharedRide = (ISharedRide) ride;
            LinkedList<IRider> list = sharedRide.getParticipants();
            if (!list.empty()) {
                list.findFirst();
                while (!list.last()) {
                    removeFromHistory(list.retrieve(), ride);
                    list.findNext();
                }
                removeFromHistory(list.retrieve(), ride);
            }
        }
    }

    /** Removes one ride (matched by ride ID) from a person's ride history, if present. */
    private void removeFromHistory(IPerson person, IRide ride) {
        LinkedList<IRide> h = person.getRideHistory();
        if (h.empty())
            return;
        h.findFirst();
        while (!h.last()) {
            if (h.retrieve().getRideId() == ride.getRideId()) {
                h.remove();
                return;
            }
            h.findNext();
        }
        if (h.retrieve().getRideId() == ride.getRideId()) // check the last ride
            h.remove();
    }

    /** If the ride is shared, adds each of its participants to result (skipping duplicates). */
    private void copyRiders(IRide ride, LinkedList<IRider> result) {
        if (!(ride instanceof ISharedRide))
            return; // private rides are ignored
        ISharedRide sharedRide = (ISharedRide) ride;
        LinkedList<IRider> list = sharedRide.getParticipants();
        if (list.empty())
            return;
        list.findFirst();
        while (!list.last()) {
            addIfNew(result, list.retrieve());
            list.findNext();
        }
        addIfNew(result, list.retrieve());
    }

    /** Inserts the rider into the list only if no rider with the same ID is already there. */
    private void addIfNew(LinkedList<IRider> list, IRider rider) {
        if (!list.empty()) {
            list.findFirst();
            while (!list.last()) {
                if (list.retrieve().getId() == rider.getId())
                    return; // already in the list
                list.findNext();
            }
            if (list.retrieve().getId() == rider.getId())
                return;
        }
        // Note: after the scan, current is the last node, so insert appends at the end
        list.insert(rider);
    }
}
