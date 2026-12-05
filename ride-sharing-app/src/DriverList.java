/**
 * Stores all drivers in a singly linked list of Node<IDriver>, kept sorted in
 * ascending order of driver ID.
 *
 * The list is sorted at insertion time, so getAll() already returns the drivers
 * in ID order and no sorting is ever needed when displaying them.
 * Both the driver ID and the vehicle plate are unique across the list.
 */
public class DriverList implements IDriverList {
    private Node<IDriver> head; // first node (smallest ID), or null when the list is empty
    private int size;           // number of drivers stored, updated by add and every remove

    /** Creates an empty driver list. */
    public DriverList() {
        head = null;
        size = 0;
    }

    /**
     * Inserts a driver in its sorted position by ID.
     * Returns false (and inserts nothing) if the driver is null, or if another
     * driver already has the same ID or the same vehicle plate.
     */
    public boolean add(IDriver driver) {
        if (driver == null)
            return false;
        // Uniqueness check: reject a duplicate ID or a duplicate plate
        if (findById(driver.getId()) != null || findByVehiclePlate(driver.getVehiclePlate()) != null)
            return false;
        Node<IDriver> tmp = new Node<IDriver>(driver);
        // Case 1: empty list, or the new ID is smaller than the head's ID -> new head
        if ((size == 0) || (driver.compareTo(head.data) < 0)) {
            tmp.next = head;
            head = tmp;
        }
        else {
            // Case 2: stop at the first node p whose ID is not smaller than the new ID.
            // q trails one node behind p, so the new node goes between q and p.
            Node<IDriver> p = head;
            Node<IDriver> q = null;
            while ((p != null) && (p.data.compareTo(driver) < 0)) {
                q = p;
                p = p.next;
            }
            // Link q -> tmp -> p (if p is null, tmp becomes the last node)
            tmp.next = p;
            q.next = tmp;
        }
        size++;
        return true;
    }

    /** Linear search by ID. Returns the driver, or null if no driver has this ID. */
    public IDriver findById(int driverId) {
        Node<IDriver> p = head;
        while (p != null) {
            if (p.data.getId() == driverId)
                return p.data;
            p = p.next;
        }
        return null;
    }

    /**
     * Returns every driver whose full name exactly equals the given name.
     * Names are not unique, so the whole list is always scanned.
     * The result is a new list (empty if nothing matched), in ID order.
     */
    public LinkedList<IDriver> findByName(String fullName) {
        LinkedList<IDriver> result = new LinkedList<IDriver>();
        Node<IDriver> p = head;
        while (p != null) {
            if (p.data.getName().equals(fullName))
                result.insert(p.data);
            p = p.next;
        }
        return result;
    }

    /** Linear search by vehicle plate. Returns the driver, or null if the plate is not used. */
    public IDriver findByVehiclePlate(String vehiclePlate) {
        Node<IDriver> p = head;
        while (p != null) {
            if (p.data.getVehiclePlate().equals(vehiclePlate))
                return p.data;
            p = p.next;
        }
        return null;
    }

    /** Returns every driver with the given vehicle type, in ID order (empty list if none). */
    public LinkedList<IDriver> findByVehicleType(VehicleType vehicleType) {
        LinkedList<IDriver> result = new LinkedList<IDriver>();
        Node<IDriver> p = head;
        while (p != null) {
            // Enum values can be compared safely with ==
            if (p.data.getVehicleType() == vehicleType)
                result.insert(p.data);
            p = p.next;
        }
        return result;
    }

    /**
     * Copies every driver into a new LinkedList, in ID order.
     * The internal list is already sorted, so one pass is enough.
     */
    public LinkedList<IDriver> getAll() {
        LinkedList<IDriver> result = new LinkedList<IDriver>();
        Node<IDriver> p = head;
        while (p != null) {
            result.insert(p.data);
            p = p.next;
        }
        return result;
    }

    /** Removes the driver with this ID. Returns true if found and removed, false otherwise. */
    public boolean removeById(int driverId) {
        Node<IDriver> p = head; // current node
        Node<IDriver> q = null; // node before p (null while p is the head)
        while (p != null) {
            if (p.data.getId() == driverId) {
                // Unlink p: move the head forward, or make q skip over p
                if (p == head)
                    head = p.next;
                else
                    q.next = p.next;
                size--;
                return true;
            }
            q = p;
            p = p.next;
        }
        return false;
    }

    /** Removes the driver with this plate. Returns true if found and removed, false otherwise. */
    public boolean removeByVehiclePlate(String vehiclePlate) {
        Node<IDriver> p = head; // current node
        Node<IDriver> q = null; // node before p
        while (p != null) {
            if (p.data.getVehiclePlate().equals(vehiclePlate)) {
                if (p == head)
                    head = p.next;
                else
                    q.next = p.next;
                size--;
                return true;
            }
            q = p;
            p = p.next;
        }
        return false;
    }

    /**
     * Removes every driver whose full name exactly equals the given name.
     * Done in a single pass: q always points to the last node that was KEPT,
     * so when a node is removed q stays where it is and only p moves on.
     * Returns the number of drivers removed.
     */
    public int removeByName(String fullName) {
        int count = 0;
        Node<IDriver> p = head; // current node
        Node<IDriver> q = null; // last kept node before p
        while (p != null) {
            if (p.data.getName().equals(fullName)) {
                // Unlink p (q does not move because p is gone)
                if (p == head)
                    head = p.next;
                else
                    q.next = p.next;
                count++;
            }
            else
                q = p; // p is kept, so it becomes the new "previous" node
            p = p.next;
        }
        size = size - count;
        return count;
    }

    /**
     * Removes every driver with the given vehicle type, using the same single-pass
     * technique as removeByName. Returns the number of drivers removed.
     */
    public int removeByVehicleType(VehicleType vehicleType) {
        int count = 0;
        Node<IDriver> p = head; // current node
        Node<IDriver> q = null; // last kept node before p
        while (p != null) {
            if (p.data.getVehicleType() == vehicleType) {
                if (p == head)
                    head = p.next;
                else
                    q.next = p.next;
                count++;
            }
            else
                q = p;
            p = p.next;
        }
        size = size - count;
        return count;
    }

    /** Returns the number of drivers stored (kept in a counter, no traversal). */
    public int size() {
        return size;
    }
}
