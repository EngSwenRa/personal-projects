// File: ReservationSystem.java
import java.io.*;

/**
 * Holds the customers and reservations and implements the operations on them:
 * adding with validation, searching, removing, building text listings, and saving to
 * and loading from files.
 */
public class ReservationSystem {
    private LinkedList<Reservation> reservations;
    private LinkedList<Customer> customers;
    private String lastError; // why the last addReservation failed

    /**
     * Creates a system with no customers and no reservations.
     */
    public ReservationSystem() {
        reservations = new LinkedList<>();
        customers = new LinkedList<>();
    }

    /**
     * Adds a customer if the ID is not used yet. Other customer fields are not validated here.
     *
     * @param c the customer to add, not {@code null}
     * @throws DuplicateCustomerException if a customer with the same ID already exists
     * @throws NullPointerException       if {@code c} is {@code null}
     */
    public void addCustomer(Customer c) throws DuplicateCustomerException {
        if (searchCustomer(c.getId()) != null) {
            throw new DuplicateCustomerException("Customer ID already exists!");
        }
        customers.add(c);
    }

    /**
     * Validates the input and adds a reservation. The reservation refers to the stored customer
     * that has the same ID as the given one. Pitch availability is not checked.
     *
     * @param reservationIdText the reservation ID as typed text; surrounding spaces are ignored,
     *                          and it must be a positive whole number that is not used yet
     * @param customer          a customer whose ID is already registered
     * @param pitch             the pitch to book, with a positive finite hourly rate
     * @param hours             the duration in hours, must be positive
     * @return the new reservation, or {@code null} if validation failed (see {@link #getLastError()})
     */
    public Reservation addReservation(String reservationIdText, Customer customer, Pitch pitch, int hours) {
        lastError = null;
        if (reservationIdText == null || reservationIdText.trim().isEmpty()) {
            return fail("Reservation ID is required.");
        }

        int id;
        try {
            id = Integer.parseInt(reservationIdText.trim());
        } catch (NumberFormatException e) {
            // Unchecked exception (Handled in place)
            return fail("Reservation ID must be a whole number.");
        }

        if (id <= 0) {
            return fail("Reservation ID must be positive.");
        }
        if (searchReservation(id) != null) {
            return fail("Reservation ID already exists!");
        }
        // Use the registered customer object, not the one passed in
        Customer stored = (customer == null) ? null : searchCustomer(customer.getId());
        if (stored == null) {
            return fail("Customer not found, please add the customer first.");
        }
        if (pitch == null) {
            return fail("A pitch is required.");
        }
        if (hours <= 0) {
            return fail("Duration must be positive.");
        }
        double rate = pitch.getHourlyRate();
        // isFinite also rejects NaN, which passes the "<= 0" comparison
        if (rate <= 0 || !Double.isFinite(rate)) {
            return fail("Hourly rate must be a positive number.");
        }

        Reservation r = new Reservation(id, stored, pitch, hours);
        reservations.add(r);
        return r;
    }

    /**
     * Records why a reservation was rejected.
     *
     * @param message the error message
     * @return always {@code null}, so callers can return the result directly
     */
    private Reservation fail(String message) {
        lastError = message;
        return null;
    }

    /**
     * Returns the reason the last call to {@link #addReservation} failed.
     *
     * @return the error message, or {@code null} if that call succeeded or none was made
     */
    public String getLastError() {
        return lastError;
    }

    /**
     * Finds a customer by ID.
     *
     * @param id the customer ID
     * @return the stored customer, or {@code null} if there is none
     */
    public Customer searchCustomer(int id) {
        Node<Customer> current = customers.getHead();
        while (current != null) {
            if (current.data.getId() == id) {
                return current.data;
            }
            current = current.next;
        }
        return null;
    }

    /**
     * Finds a reservation by ID.
     *
     * @param reservationId the reservation ID
     * @return the reservation, or {@code null} if there is none
     */
    public Reservation searchReservation(int reservationId) {
        return searchReservation(reservationId, 0);
    }

    /**
     * Searches recursively for a reservation, starting at a list position.
     *
     * @param reservationId the reservation ID
     * @param index         the position to examine first, not negative
     * @return the reservation, or {@code null} if it is not found from that position on
     */
    private Reservation searchReservation(int reservationId, int index) {
        if (index >= reservations.size()) {
            return null; // base case: reached the end
        }
        Reservation r = reservations.get(index);
        if (r.getReservationId() == reservationId) {
            return r; // base case: found it
        }
        return searchReservation(reservationId, index + 1);
    }

    /**
     * Removes a customer together with all of that customer's reservations.
     *
     * @param id the customer ID
     * @return {@code true} if the customer existed and was removed
     */
    public boolean removeCustomer(int id) {
        Customer c = searchCustomer(id);
        if (c == null) {
            return false;
        }
        // Go backwards so removing does not shift the indices we still need
        for (int i = reservations.size() - 1; i >= 0; i--) {
            if (reservations.get(i).getReservationCustomer().equals(c)) {
                reservations.remove(i);
            }
        }
        for (int i = 0; i < customers.size(); i++) {
            if (customers.get(i).equals(c)) {
                customers.remove(i);
                break;
            }
        }
        return true;
    }

    /**
     * Removes the reservation with the given ID.
     *
     * @param reservationId the reservation ID
     * @return {@code true} if a reservation was removed
     */
    public boolean removeReservation(int reservationId) {
        for (int i = 0; i < reservations.size(); i++) {
            if (reservations.get(i).getReservationId() == reservationId) {
                reservations.remove(i);
                return true;
            }
        }
        return false;
    }

    /**
     * Builds a listing of the reservations of one customer.
     *
     * @param c the customer, may be {@code null}
     * @return the listing, a note that there are no reservations, or a "not found" line if {@code c} is {@code null}
     */
    public String getCustomerReservationsText(Customer c) {
        if (c == null) {
            return "Customer not found.\n";
        }
        StringBuilder sb = new StringBuilder("=== RESERVATIONS FOR " + c.getName() + " ===\n");
        boolean found = false;
        Node<Reservation> current = reservations.getHead();
        while (current != null) {
            if (current.data.getReservationCustomer().equals(c)) {
                sb.append(current.data).append("\n\n");
                found = true;
            }
            current = current.next;
        }
        if (!found) {
            sb.append("No reservations for this customer.\n");
        }
        return sb.toString();
    }

    /**
     * Builds a listing of all customers. Despite the name, nothing is printed.
     *
     * @return the listing text
     */
    public String displayAllCustomers() {
        StringBuilder sb = new StringBuilder("=== ALL CUSTOMERS ===\n");
        if (customers.isEmpty()) {
            sb.append("(no customers)\n");
        }
        Node<Customer> current = customers.getHead();
        while (current != null) {
            sb.append(current.data).append("\n");
            current = current.next;
        }
        return sb.toString();
    }

    /**
     * Builds a listing of all reservations. Despite the name, nothing is printed.
     *
     * @return the listing text
     */
    public String displayAllReservations() {
        StringBuilder sb = new StringBuilder("=== ALL RESERVATIONS ===\n");
        if (reservations.isEmpty()) {
            sb.append("(no reservations)\n");
        }
        Node<Reservation> current = reservations.getHead();
        while (current != null) {
            sb.append(current.data).append("\n\n");
            current = current.next;
        }
        return sb.toString();
    }

    /**
     * Builds the customer listing followed by the reservation listing.
     *
     * @return the combined text
     */
    public String displayAll() {
        return displayAllCustomers() + "\n" + displayAllReservations();
    }

    /**
     * Returns the number of customers.
     *
     * @return the customer count
     */
    public int getCustomerCount() {
        return customers.size();
    }

    /**
     * Returns the number of reservations.
     *
     * @return the reservation count
     */
    public int getReservationCount() {
        return reservations.size();
    }

    /**
     * Saves the customers and the reservations to two files, overwriting them. Each file holds
     * the number of objects followed by the serialized objects. The customers file is written first.
     *
     * @param customersFile    path of the customers file
     * @param reservationsFile path of the reservations file
     * @throws IOException if a file cannot be written
     */
    public void saveToFile(String customersFile, String reservationsFile) throws IOException {
        writeList(customers, customersFile);
        writeList(reservations, reservationsFile);
    }

    /**
     * Replaces the current data with the contents of two files written by {@link #saveToFile}.
     * The current lists are replaced only if both files load.
     *
     * @param customersFile    path of the customers file
     * @param reservationsFile path of the reservations file
     * @throws IOException            if a file cannot be read or holds invalid data
     * @throws ClassNotFoundException if a file refers to a class that cannot be found
     */
    public void loadFromFile(String customersFile, String reservationsFile)
            throws IOException, ClassNotFoundException {
        LinkedList<Customer> newCustomers = readList(customersFile, Customer.class);
        LinkedList<Reservation> newReservations = readList(reservationsFile, Reservation.class);
        customers = newCustomers;
        reservations = newReservations;
    }

    /**
     * Writes a list to a file as an element count followed by each element, using Java serialization.
     *
     * @param <T>      the element type
     * @param list     the list to write; its elements must be serializable
     * @param filename path of the file, overwritten if it exists
     * @throws IOException if writing fails
     */
    private static <T> void writeList(LinkedList<T> list, String filename) throws IOException {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(filename))) {
            // The count comes first so that reading knows how many objects follow
            out.writeInt(list.size());
            Node<T> current = list.getHead();
            while (current != null) {
                out.writeObject(current.data);
                current = current.next;
            }
        }
    }

    /**
     * Reads a list written by {@link #writeList}.
     *
     * @param <T>      the element type
     * @param filename path of the file
     * @param type     the class every element must be an instance of
     * @return the list that was read, in file order
     * @throws IOException            if reading fails, the count is negative or an element has the wrong type
     * @throws ClassNotFoundException if the class of a stored object cannot be found
     */
    private static <T> LinkedList<T> readList(String filename, Class<T> type)
            throws IOException, ClassNotFoundException {
        try (FileInputStream file = new FileInputStream(filename);
             ObjectInputStream in = new ObjectInputStream(file)) {
            int count = in.readInt();
            if (count < 0) {
                throw new IOException("Invalid object count in " + filename);
            }
            LinkedList<T> list = new LinkedList<>();
            for (int i = 0; i < count; i++) {
                // Generics are erased at run time, so check each object's class explicitly
                Object item = in.readObject();
                if (!type.isInstance(item)) {
                    throw new IOException("Unexpected data in " + filename);
                }
                list.add(type.cast(item));
            }
            return list;
        }
    }
}
