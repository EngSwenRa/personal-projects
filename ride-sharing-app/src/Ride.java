/**
 * Base class for every ride (private or shared).
 *
 * Holds the data common to both kinds of ride: a unique ride ID, the pickup and
 * drop-off locations and times, and the assigned driver. Subclasses only add the
 * rider information and implement hasRider().
 * Rides are ordered alphabetically by pickup location (case-insensitive).
 */
public abstract class Ride implements IRide {

    // Shared counter used to give every new ride a unique ID (1, 2, 3, ...)
    private static int nextRideId = 1;

    private final int rideId;            // unique ID, never changes
    private String pickupLocation;
    private final IDateTime pickupTime;  // times are final: a ride cannot be rescheduled
    private final IDateTime dropoffTime;
    private String dropoffLocation;
    private IDriver driver;

    /**
     * Creates a ride and assigns it the next free ride ID.
     * Protected because only subclasses (PrivateRide, SharedRide) create rides.
     */
    protected Ride(String pickupLocation, IDateTime pickupTime, IDateTime dropoffTime,
                   String dropoffLocation, IDriver driver) {
        this.rideId = nextRideId++; // take the current value, then advance the counter
        this.pickupLocation = pickupLocation;
        this.pickupTime = pickupTime;
        this.dropoffTime = dropoffTime;
        this.dropoffLocation = dropoffLocation;
        this.driver = driver;
    }

    // ----- Getters and setters -----

    /** Returns the ride's unique ID. */
    @Override
    public int getRideId() {
        return rideId;
    }

    /** Returns the pickup location. */
    @Override
    public String getPickupLocation() {
        return pickupLocation;
    }

    /** Sets the pickup location. */
    @Override
    public void setPickupLocation(String pickupLocation) {
        this.pickupLocation = pickupLocation;
    }

    /** Returns the pickup date/time. */
    @Override
    public IDateTime getPickupTime() {
        return pickupTime;
    }

    /** Returns the drop-off date/time. */
    @Override
    public IDateTime getDropoffTime() {
        return dropoffTime;
    }

    /** Returns the drop-off location. */
    @Override
    public String getDropoffLocation() {
        return dropoffLocation;
    }

    /** Sets the drop-off location. */
    @Override
    public void setDropoffLocation(String dropoffLocation) {
        this.dropoffLocation = dropoffLocation;
    }

    /** Returns the driver assigned to this ride. */
    @Override
    public IDriver getDriver() {
        return driver;
    }

    /** Sets the driver assigned to this ride. */
    @Override
    public void setDriver(IDriver driver) {
        this.driver = driver;
    }

    /** Returns true if the rider with this ID takes part in the ride (defined by each subclass). */
    @Override
    public abstract boolean hasRider(int riderId);

    /**
     * Orders rides alphabetically by pickup location, ignoring upper/lower case.
     * RideList uses this to keep its rides sorted.
     */
    @Override
    public int compareTo(IRide other) {
        return pickupLocation.compareToIgnoreCase(other.getPickupLocation());
    }

    /** One-line description: ride ID, pickup, drop-off and driver. */
    @Override
    public String toString() {
        return "Ride #" + rideId
                + " | From: " + pickupLocation + " at " + pickupTime.format()
                + " | To: " + dropoffLocation + " at " + dropoffTime.format()
                + " | Driver: " + driver.getName() + " (ID " + driver.getId() + ")";
    }
}
