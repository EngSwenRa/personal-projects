// File: ReservationSystem.java
import java.io.*;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFileAttributeView;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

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
     * the number of objects followed by the serialized objects. Both files are first written
     * completely to temporary files in their folders and only then moved into place, so a failed
     * write changes neither file. If the second move fails, the previous customers file is put back.
     * The two moves are not one step: if the program or the machine stops between them, the
     * customers file is new and the reservations file is old.
     *
     * @param customersFile    path of the customers file
     * @param reservationsFile path of the reservations file
     * @throws IOException if a file cannot be written or replaced
     */
    public void saveToFile(String customersFile, String reservationsFile) throws IOException {
        Path customersTarget = resolveTarget(customersFile);
        Path reservationsTarget = resolveTarget(reservationsFile);
        Path newCustomers = temporaryPath(customersTarget);
        Path newReservations = temporaryPath(reservationsTarget);
        Path oldCustomers = temporaryPath(customersTarget);
        boolean keepOldCustomers = false;
        try {
            writeList(customers, newCustomers, customersTarget);
            writeList(reservations, newReservations, reservationsTarget);
            boolean hadCustomers = Files.exists(customersTarget);
            if (hadCustomers) {
                Files.copy(customersTarget, oldCustomers, StandardCopyOption.COPY_ATTRIBUTES);
            }
            moveFile(newCustomers, customersTarget);
            try {
                moveFile(newReservations, reservationsTarget);
            } catch (IOException e) {
                try {
                    if (hadCustomers) {
                        moveFile(oldCustomers, customersTarget);
                    } else {
                        Files.delete(customersTarget);
                    }
                } catch (IOException restoreFailure) {
                    keepOldCustomers = true;
                    IOException failure = new IOException("Saving failed and " + customersTarget
                            + " could not be restored"
                            + (hadCustomers ? "; its previous contents are in " + oldCustomers : ""), e);
                    failure.addSuppressed(restoreFailure);
                    throw failure;
                }
                throw e;
            }
        } finally {
            deleteIfPossible(newCustomers);
            deleteIfPossible(newReservations);
            if (!keepOldCustomers) {
                deleteIfPossible(oldCustomers);
            }
        }
    }

    /**
     * Copies a file to a new file next to it, named after the original and the current time.
     * An existing file is never overwritten.
     *
     * @param filename path of the file to copy
     * @return the path of the copy
     * @throws IOException if the file cannot be copied
     */
    static Path backupFile(String filename) throws IOException {
        Path original = Path.of(filename).toAbsolutePath();
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        String base = original.getFileName() + ".backup-" + stamp;
        for (int number = 1; ; number++) {
            Path copy = original.resolveSibling(base + (number == 1 ? "" : "-" + number) + ".dat");
            try {
                return Files.copy(original, copy);
            } catch (FileAlreadyExistsException e) {
                // taken by an earlier backup of the same second: try the next number
            }
        }
    }

    /**
     * Moves a file over another one, in a single step where the file system supports it.
     * Tests override this method to simulate a failure.
     *
     * @param source the file to move
     * @param target the file to replace
     * @throws IOException if the file cannot be moved
     */
    void moveFile(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /**
     * Finds the file that saving to a path would replace, and refuses one that must not be replaced.
     * A link is followed, so the file it points to is replaced and the link stays.
     *
     * @param filename path of a data file
     * @return the absolute path of the file to replace
     * @throws IOException if the path is a folder or a file without write permission
     */
    private static Path resolveTarget(String filename) throws IOException {
        Path path = Path.of(filename).toAbsolutePath();
        if (!Files.exists(path)) {
            return path;
        }
        if (Files.isDirectory(path)) {
            throw new IOException(filename + " is a folder");
        }
        if (!Files.isWritable(path)) {
            throw new AccessDeniedException(filename);
        }
        return path.toRealPath();
    }

    /**
     * Chooses an unused name for a temporary file next to a data file. Nothing is created.
     *
     * @param target the data file
     * @return the temporary path
     */
    private static Path temporaryPath(Path target) {
        return target.resolveSibling(target.getFileName() + "." + UUID.randomUUID() + ".tmp");
    }

    /**
     * Deletes a temporary file if it exists. A failure is ignored: a leftover temporary file is
     * harmless, and it must not hide the result of the save.
     *
     * @param file the file to delete
     */
    private static void deleteIfPossible(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            // nothing useful can be done
        }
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
     * Writes a list to a new file as an element count followed by each element, using Java serialization,
     * and forces it to the disk. The file gets the permissions of the file it is going to replace.
     *
     * @param <T>      the element type
     * @param list     the list to write; its elements must be serializable
     * @param file     path of the new file
     * @param replaced the data file that the new file is going to replace; it may not exist yet
     * @throws IOException if writing fails
     */
    private static <T> void writeList(LinkedList<T> list, Path file, Path replaced) throws IOException {
        Files.createFile(file);
        try (FileOutputStream bytes = new FileOutputStream(file.toFile());
             ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            // The count comes first so that reading knows how many objects follow
            out.writeInt(list.size());
            Node<T> current = list.getHead();
            while (current != null) {
                out.writeObject(current.data);
                current = current.next;
            }
            out.flush();
            bytes.getFD().sync();
        }
        if (Files.exists(replaced) && Files.getFileAttributeView(replaced, PosixFileAttributeView.class) != null) {
            Files.setPosixFilePermissions(file, Files.getPosixFilePermissions(replaced));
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
