public class RiderList implements IRiderList {
    private Node<IRider> head;
    private int size;

    /** Creates an empty rider list. */
    public RiderList() {
        head = null;
        size = 0;
    }

    /**
     * Inserts a rider in its sorted position by ID (using compareTo).
     * Returns false if a rider with the same ID is already in the list.
     */
    public boolean add(IRider rider) {
        if (head == null || rider.compareTo(head.data) < 0) {
            Node<IRider> tmp = new Node<IRider>(rider);
            tmp.next = head;
            head = tmp;
            size++;
            return true;
        }
        Node<IRider> p = head;
        while (p.next != null && p.next.data.compareTo(rider) < 0)
            p = p.next;
        if (p.data.compareTo(rider) == 0
                || (p.next != null && p.next.data.compareTo(rider) == 0))
            return false;
        Node<IRider> tmp = new Node<IRider>(rider);
        tmp.next = p.next;
        p.next = tmp;
        size++;
        return true;
    }

    /** Searches the list for a rider with this ID. Returns the rider, or null if not found. */
    public IRider findById(int riderId) {
        Node<IRider> p = head;
        while (p != null) {
            if (p.data.getId() == riderId)
                return p.data;
            else
            p = p.next;
        }
        return null;
        
    }

    /** Returns every rider whose full name exactly equals the given name (empty list if none). */
    public LinkedList<IRider> findByName(String Name) {
        LinkedList<IRider> result = new LinkedList<IRider>();
        Node<IRider> p = head;
        while (p != null) {
            if (p.data.getName().equals(Name))
                result.insert(p.data);
            p = p.next;
        }
        return result;
    }

    /** Searches for a rider by email, ignoring upper/lower case. Returns the rider, or null if not found. */
    public IRider findByEmail(String email) {
        Node<IRider> p = head;
        while (p != null) {
            if (p.data.getEmail().equalsIgnoreCase(email))
                return p.data;
            else
            p = p.next;
        }
        return null;
    }

    /** Returns every rider from the given home city, ignoring upper/lower case (empty list if none). */
    public LinkedList<IRider> findByHomeCity(String homeCity) {
        LinkedList<IRider> result = new LinkedList<IRider>();
        Node<IRider> p = head;
        while (p != null) {
            if (p.data.getHomeCity().equalsIgnoreCase(homeCity))
                result.insert(p.data);
            p = p.next;
        }
        return result;
    }

    /** Returns all riders in a new list, in ID order. */
    public LinkedList<IRider> getAll() {
        LinkedList<IRider> result = new LinkedList<IRider>();
        Node<IRider> p = head;
        while (p != null) {
            result.insert(p.data);
            p = p.next;
        }
        return result;
    }

    /** Removes the rider with this ID. Returns true if found and removed, false otherwise. */
    public boolean removeById(int riderId) {
        if (head == null)
            return false;
        if (head.data.getId() == riderId) {
            head = head.next;
            size--;
            return true;
        }
        Node<IRider> p = head;
        while (p.next != null) {
            if (p.next.data.getId() == riderId) {
                p.next = p.next.next;
                size--;
                return true;
            }
            else
            p = p.next;
        }
        return false;
    }

    /** Removes the rider with this email (ignoring case). Returns true if found and removed, false otherwise. */
    public boolean removeByEmail(String email) {
        if (head == null)
            return false;
        if (head.data.getEmail().equalsIgnoreCase(email)) {
            head = head.next;
            size--;
            return true;
        }
        Node<IRider> p = head;
        while (p.next != null) {
            if (p.next.data.getEmail().equalsIgnoreCase(email)) {
                p.next = p.next.next;
                size--;
                return true;
            }
            else
            p = p.next;
        }
        return false;
    }

    /**
     * Removes every rider whose full name exactly equals the given name.
     * Matching riders at the front are removed first, then the rest of the list is checked.
     * Returns the number of riders removed.
     */
    public int removeByName(String Name) {
        int count = 0;
        while (head != null && head.data.getName().equals(Name)) {
            head = head.next;
            count++;
        }
        Node<IRider> p = head;
        while (p != null && p.next != null) {
            if (p.next.data.getName().equals(Name)) {
                p.next = p.next.next;
                count++;
            } else {
                p = p.next;
            }
        }
        size-= count;
        return count;
    }

    /**
     * Removes every rider from the given home city (ignoring case).
     * Returns the number of riders removed.
     */
    public int removeByHomeCity(String homeCity) {
        int count = 0;
        while (head != null && head.data.getHomeCity().equalsIgnoreCase(homeCity)) {
            head = head.next;
            count++;
        }
        Node<IRider> p = head;
        while (p != null && p.next != null) {
            if (p.next.data.getHomeCity().equalsIgnoreCase(homeCity)) {
                p.next = p.next.next;
                count++;
            } else {
                p = p.next;
            }
        }
        size -= count;
        return count;
    }

    /** Returns the number of riders stored. */
    public int size() {
        return size;
    }
}
