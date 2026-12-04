/**
 * A ride: pickup and drop-off locations, a time slot and a driver. These fields
 * are immutable. The ride ID is assigned by RideSharingSystem, and rides are
 * compared by ride ID. Which riders take part is decided by the subclasses.
 */
public abstract class Ride implements IRide {
    private final int rideId;
    private final String pickupLocation;
    private final String dropoffLocation;
    private final ITimeSlot timeSlot;
    private final IDriver driver;

    public Ride(int rideId, String pickupLocation, String dropoffLocation, ITimeSlot timeSlot, IDriver driver) {
        if (pickupLocation == null || dropoffLocation == null || timeSlot == null || driver == null)
            throw new IllegalArgumentException("A ride needs both locations, a time slot and a driver");
        this.rideId = rideId;
        this.pickupLocation = pickupLocation;
        this.dropoffLocation = dropoffLocation;
        this.timeSlot = timeSlot;
        this.driver = driver;
    }

    @Override
    public int getRideId() {
        return rideId;
    }

    @Override
    public String getPickupLocation() {
        return pickupLocation;
    }

    @Override
    public String getDropoffLocation() {
        return dropoffLocation;
    }

    @Override
    public ITimeSlot getTimeSlot() {
        return timeSlot;
    }

    @Override
    public IDriver getDriver() {
        return driver;
    }

    /** By ride ID. Two comparisons rather than a subtraction, which can overflow. */
    @Override
    public int compareTo(IRide other) {
        if (rideId < other.getRideId())
            return -1;
        if (rideId > other.getRideId())
            return 1;
        return 0;
    }

    @Override
    public String toString() {
        return "Ride #" + rideId + " | From: " + pickupLocation + " | To: " + dropoffLocation
                + " | Time: " + timeSlot + " | Driver: " + driver.getName() + " (ID " + driver.getId() + ")";
    }
}
