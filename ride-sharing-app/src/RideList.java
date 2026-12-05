/**
 * Stores all rides (private and shared) in a singly linked list of Node<IRide>,
 * kept sorted alphabetically by pickup location.
 *
 * Because the order is maintained at insertion time, getAllAlphabetically()
 * only needs a single pass and never sorts.
 */
public class RideList implements IRideList {

    private Node<IRide> head; // first ride in alphabetical order, or null if empty
    private int size;         // number of rides stored

    /** Creates an empty ride list. */
    public RideList() {
        head = null;
        size = 0;
    }

    /**
     * Inserts a ride in its alphabetical position by pickup location.
     * Rides with the same pickup location are placed after the existing ones
     * (the "<= 0" in the loop), so equal locations keep their insertion order.
     * Always returns true.
     */
    @Override
    public boolean addRide(IRide ride) {
        Node<IRide> tmp = new Node<IRide>(ride);

        // Case 1: empty list, or the ride comes before the current head -> new head
        if (head == null || ride.compareTo(head.data) < 0) {
            tmp.next = head;
            head = tmp;
        } else {
            // Case 2: move p forward while the NEXT ride is not after the new one.
            // The new ride is then linked right after p.
            Node<IRide> p = head;
            while (p.next != null && p.next.data.compareTo(ride) <= 0)
                p = p.next;
            tmp.next = p.next;
            p.next = tmp;
        }
        size++;
        return true;
    }

    /**
     * Removes the ride with this ride ID.
     * The list is sorted by location, not by ID, so there is no early stop:
     * in the worst case every ride is checked.
     * Returns true if found and removed, false otherwise.
     */
    @Override
    public boolean removeRideById(int rideId) {
        if (head == null)
            return false;

        // Special case: the ride to remove is the head
        if (head.data.getRideId() == rideId) {
            head = head.next;
            size--;
            return true;
        }

        // General case: look one node ahead so p is the node BEFORE the one removed
        Node<IRide> p = head;
        while (p.next != null) {
            if (p.next.data.getRideId() == rideId) {
                p.next = p.next.next; // skip over the removed node
                size--;
                return true;
            }
            p = p.next;
        }
        return false;
    }

    /** Copies all rides into a new LinkedList; they are already in alphabetical order. */
    @Override
    public LinkedList<IRide> getAllAlphabetically() {
        LinkedList<IRide> result = new LinkedList<IRide>();
        Node<IRide> p = head;
        while (p != null) {
            result.insert(p.data);
            p = p.next;
        }
        return result;
    }

    /**
     * Returns every ride whose pickup location matches (case-insensitive).
     * Pickup locations can repeat, so the whole list is scanned.
     */
    @Override
    public LinkedList<IRide> findByPickupLocation(String pickupLocation) {
        LinkedList<IRide> result = new LinkedList<IRide>();
        Node<IRide> p = head;
        while (p != null) {
            if (p.data.getPickupLocation().equalsIgnoreCase(pickupLocation))
                result.insert(p.data);
            p = p.next;
        }
        return result;
    }

    /** Returns every ride (private or shared) that includes a rider with this exact full name. */
    @Override
    public LinkedList<IRide> findByRiderName(String riderFullName) {
        LinkedList<IRide> result = new LinkedList<IRide>();
        Node<IRide> p = head;
        while (p != null) {
            if (involvesRiderNamed(p.data, riderFullName))
                result.insert(p.data);
            p = p.next;
        }
        return result;
    }

    /** Returns the number of rides stored (kept in a counter, no traversal). */
    @Override
    public int size() {
        return size;
    }

    /**
     * Helper: true if the ride has a rider with this full name.
     * A private ride checks its single rider; a shared ride walks its participants.
     */
    private boolean involvesRiderNamed(IRide ride, String fullName) {
        if (ride instanceof IPrivateRide)
            return ((IPrivateRide) ride).getRider().getName().equals(fullName);

        // Otherwise it is a shared ride: scan its participant list
        LinkedList<IRider> participants = ((ISharedRide) ride).getParticipants();
        if (participants.empty())
            return false;

        // Standard LinkedList traversal: loop until the last element,
        // then check the last element separately after the loop
        participants.findFirst();
        while (!participants.last()) {
            if (participants.retrieve().getName().equals(fullName))
                return true;
            participants.findNext();
        }
        return participants.retrieve().getName().equals(fullName);
    }
}
