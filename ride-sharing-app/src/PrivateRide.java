/**
 * A private ride: one driver and exactly one rider.
 * All the common ride data (locations, times, driver, ID) lives in Ride;
 * this class only adds the single rider.
 */
public class PrivateRide extends Ride implements IPrivateRide {

    private IRider rider; // the only rider on this ride

    /** Creates a private ride; the ride ID is assigned by the Ride constructor. */
    public PrivateRide(String pickupLocation, IDateTime pickupTime, IDateTime dropoffTime,
                       String dropoffLocation, IDriver driver, IRider rider) {
        super(pickupLocation, pickupTime, dropoffTime, dropoffLocation, driver);
        this.rider = rider;
    }

    /** Returns the rider of this private ride. */
    @Override
    public IRider getRider() {
        return rider;
    }

    /** Sets the rider of this private ride. */
    @Override
    public void setRider(IRider rider) {
        this.rider = rider;
    }

    /** A private ride has one rider, so this is a single ID comparison. */
    @Override
    public boolean hasRider(int riderId) {
        return rider.getId() == riderId;
    }

    /** Adds a [PRIVATE] tag and the rider's name and ID to the common ride description. */
    @Override
    public String toString() {
        return "[PRIVATE] " + super.toString()
                + " | Rider: " + rider.getName() + " (ID " + rider.getId() + ")";
    }
}
