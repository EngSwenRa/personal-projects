// File: ReservationSystem.java
import java.io.*;

public class ReservationSystem {
    private LinkedList<Reservation> reservations;
    private LinkedList<Customer> customers;
    private String lastError; // why the last addReservation failed

    public ReservationSystem() {
        reservations = new LinkedList<>();
        customers = new LinkedList<>();
    }

    // Checked exception (Propagated to the caller)
    public void addCustomer(Customer c) throws DuplicateCustomerException {
        if (searchCustomer(c.getId()) != null) {
            throw new DuplicateCustomerException("Customer ID already exists!");
        }
        customers.add(c);
    }

    // Returns the new reservation, or null (see getLastError)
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
        if (rate <= 0 || !Double.isFinite(rate)) {
            return fail("Hourly rate must be a positive number.");
        }

        Reservation r = new Reservation(id, stored, pitch, hours);
        reservations.add(r);
        return r;
    }

    // Saves the error message and returns null
    private Reservation fail(String message) {
        lastError = message;
        return null;
    }

    public String getLastError() {
        return lastError;
    }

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

    public Reservation searchReservation(int reservationId) {
        return searchReservation(reservationId, 0);
    }

    // Recursive search starting at the given list index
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

    // Removes a customer together with their reservations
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

    public boolean removeReservation(int reservationId) {
        for (int i = 0; i < reservations.size(); i++) {
            if (reservations.get(i).getReservationId() == reservationId) {
                reservations.remove(i);
                return true;
            }
        }
        return false;
    }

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

    public String displayAll() {
        return displayAllCustomers() + "\n" + displayAllReservations();
    }

    public int getCustomerCount() {
        return customers.size();
    }

    public int getReservationCount() {
        return reservations.size();
    }

    // Each file holds the number of objects followed by the objects
    public void saveToFile(String customersFile, String reservationsFile) throws IOException {
        writeList(customers, customersFile);
        writeList(reservations, reservationsFile);
    }

    // The current lists are replaced only if both files load
    public void loadFromFile(String customersFile, String reservationsFile)
            throws IOException, ClassNotFoundException {
        LinkedList<Customer> newCustomers = readList(customersFile, Customer.class);
        LinkedList<Reservation> newReservations = readList(reservationsFile, Reservation.class);
        customers = newCustomers;
        reservations = newReservations;
    }

    private static <T> void writeList(LinkedList<T> list, String filename) throws IOException {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(filename))) {
            out.writeInt(list.size());
            Node<T> current = list.getHead();
            while (current != null) {
                out.writeObject(current.data);
                current = current.next;
            }
        }
    }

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
