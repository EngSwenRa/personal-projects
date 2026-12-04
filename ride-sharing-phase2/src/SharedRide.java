/** A ride with two or more riders. The participants are kept in a BST keyed by rider ID. */
public class SharedRide extends Ride implements ISharedRide {
    private final IBST<Integer, IRider> participants = new BST<Integer, IRider>();

    public SharedRide(int rideId, String pickupLocation, String dropoffLocation, ITimeSlot timeSlot, IDriver driver) {
        super(rideId, pickupLocation, dropoffLocation, timeSlot, driver);
    }

    /** Participants sorted by rider ID, from one in-order traversal. O(n) */
    @Override
    public LinkedList<IRider> getParticipants() {
        return participants.inOrder();
    }

    /** Returns false if the rider is already a participant. O(h) */
    @Override
    public boolean addParticipant(IRider rider) {
        return participants.insert(rider.getId(), rider);
    }

    /** Returns false if the rider is not a participant. O(h) */
    @Override
    public boolean removeParticipantById(int riderId) {
        return participants.removeKey(riderId);
    }

    @Override
    public boolean isEmpty() {
        return participants.empty();
    }

    @Override
    public boolean hasRider(int riderId) {
        return participants.findKey(riderId);
    }

    @Override
    public String toString() {
        String s = "Shared " + super.toString() + " | Riders: ";
        LinkedList<IRider> list = getParticipants();
        if (list.empty())
            return s + "none";
        list.findFirst();
        while (!list.last()) {
            s += list.retrieve().getId() + " " + list.retrieve().getName() + ", ";
            list.findNext();
        }
        return s + list.retrieve().getId() + " " + list.retrieve().getName();
    }
}
