public class SharedRide extends Ride implements ISharedRide {
    private LinkedList<IRider> participants;

    /**
     * Creates a shared ride with an empty participant list.
     * The ride ID and the common ride data are set by the Ride constructor.
     */
    public SharedRide(String pickupLocation, IDateTime pickupTime, IDateTime dropoffTime,
                      String dropoffLocation, IDriver driver) {
        super(pickupLocation, pickupTime, dropoffTime, dropoffLocation, driver);
        participants = new LinkedList<IRider>();
    }

    /** Returns the list of riders on this shared ride. */
    public LinkedList<IRider> getParticipants() {
        return participants;
    }

    /**
     * Adds a rider at the end of the participant list.
     * Returns false if the rider is already on this ride.
     */
    public boolean addParticipant(IRider rider) {
        if (hasRider(rider.getId()))
            return false;
        if (participants.empty()) {
            participants.insert(rider);
            return true;
        }
        participants.findFirst();
        while (!participants.last())
            participants.findNext();
        participants.insert(rider);
        return true;
    }

    /**
     * Removes the rider with this ID from the participant list.
     * Returns true if the rider was found and removed, false otherwise.
     */
    public boolean removeParticipantById(int riderId) {
        if (participants.empty())
            return false;
        participants.findFirst();
        while (!participants.last()) {
            if (participants.retrieve().getId() == riderId) {
                participants.remove();
                return true;
            }
            participants.findNext();
        }
        if (participants.retrieve().getId() == riderId) {
            participants.remove();
            return true;
        }
        return false;
    }

    /** Returns true if no riders are left on this ride. */
    public boolean isEmpty() {
        return participants.empty();
    }

    /** Returns true if a rider with this ID is a participant of this ride. */
    public boolean hasRider(int riderId) {
        if (participants.empty())
            return false;
        participants.findFirst();
        while (!participants.last()) {
            if (participants.retrieve().getId() == riderId)
                return true;
            participants.findNext();
        }
        return participants.retrieve().getId() == riderId;
    }

    /** Returns the ride details followed by each rider's ID and name (or "none"). */
    public String toString() {
        String s = "Shared  " + super.toString() + " | Riders: ";
        if (participants.empty())
            return s + "none";
        participants.findFirst();
        while (!participants.last()) {
            IRider r = participants.retrieve();
            s = s + r.getId() + " " + r.getName() + ", ";
            participants.findNext();
        }
        IRider r = participants.retrieve();
        return s + r.getId() + " " + r.getName();
    }
}
