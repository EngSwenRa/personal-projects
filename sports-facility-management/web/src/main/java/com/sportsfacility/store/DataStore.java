package com.sportsfacility.store;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Function;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import com.sportsfacility.domain.Customer;
import com.sportsfacility.domain.Equipment;
import com.sportsfacility.domain.FootballPitch;
import com.sportsfacility.domain.LinkedList;
import com.sportsfacility.domain.PadelCourt;
import com.sportsfacility.domain.Pitch;
import com.sportsfacility.domain.Reservation;
import com.sportsfacility.domain.Sport;

/**
 * All data, kept in memory and mirrored to JSON files. A single read/write lock guards it. A change is prepared on a
 * copy, written to disk, and only then published, so a failed write leaves nothing behind. One data directory must
 * be used by one running instance only.
 */
public class DataStore {
    private static final int VERSION = 1;
    static final String CATALOG = "catalog.json";
    static final String CUSTOMERS = "customers.json";
    static final String RESERVATIONS = "reservations.json";

    private final ReadWriteLock lock = new ReentrantReadWriteLock(true);
    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(SerializationFeature.INDENT_OUTPUT);
    private final Path directory;
    private final FileWriter writer;
    private final Catalog catalog;
    private LinkedList<Customer> customers;
    private LinkedList<Reservation> reservations;

    /**
     * Opens the store with the atomic file writer.
     *
     * @param directory the data directory, created if missing
     * @throws StoreException if the directory cannot be created, a data file is unusable or the initial catalog
     *     cannot be saved
     */
    public DataStore(Path directory) {
        this(directory, new AtomicFileWriter());
    }

    /**
     * Opens the store and loads the catalog, customers and reservations.
     *
     * @param directory the data directory, created if missing
     * @param writer the writer used for saving
     * @throws StoreException if the directory cannot be created, a data file is unusable or the initial catalog
     *     cannot be saved
     */
    public DataStore(Path directory, FileWriter writer) {
        this.directory = directory;
        this.writer = writer;
        try {
            Files.createDirectories(directory);
        } catch (IOException e) {
            throw new StoreException("Cannot create data directory " + directory, e);
        }
        this.catalog = loadCatalog();
        this.customers = loadCustomers();
        this.reservations = loadReservations();
    }

    /**
     * Returns the catalog, which does not change while the application runs.
     *
     * @return the catalog
     */
    public Catalog catalog() {
        return catalog;
    }

    /**
     * Runs a read under the shared lock. The view must not be kept after the call.
     *
     * @param <T> type of the result
     * @param action the query
     * @return the result of the action
     */
    public <T> T read(Function<View, T> action) {
        lock.readLock().lock();
        try {
            return action.apply(new View(customers, reservations));
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Runs a change under the exclusive lock. If the action or the disk write throws, memory and disk keep their
     * previous content. One change may touch only one file, which keeps every change atomic.
     *
     * @param <T> type of the result
     * @param action the change
     * @return the result of the action
     * @throws IllegalStateException if the action modifies both customers and reservations
     * @throws StoreException if the changed data cannot be saved
     */
    public <T> T write(Function<Transaction, T> action) {
        lock.writeLock().lock();
        try {
            Transaction tx = new Transaction(customers, reservations);
            T result = action.apply(tx);
            if (tx.newCustomers != null && tx.newReservations != null) {
                throw new IllegalStateException("A change may modify only one data file");
            }
            if (tx.newCustomers != null) {
                // Memory is updated only after the file has been written successfully.
                persist(CUSTOMERS, toFile(tx.newCustomers));
                customers = tx.newCustomers;
            }
            if (tx.newReservations != null) {
                persist(RESERVATIONS, toReservationsFile(tx.newReservations));
                reservations = tx.newReservations;
            }
            return result;
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Read access to the data as it was when the lock was taken. Pending changes of a transaction are not visible
     * through these methods.
     */
    public static class View {
        final LinkedList<Customer> customerList;
        final LinkedList<Reservation> reservationList;

        /**
         * Creates a view over the given lists.
         *
         * @param customers the customers
         * @param reservations the reservations
         */
        View(LinkedList<Customer> customers, LinkedList<Reservation> reservations) {
            this.customerList = customers;
            this.reservationList = reservations;
        }

        /**
         * Returns all customers.
         *
         * @return an unmodifiable copy of the list
         */
        public List<Customer> customers() {
            return customerList.stream().toList();
        }

        /**
         * Returns all reservations.
         *
         * @return an unmodifiable copy of the list
         */
        public List<Reservation> reservations() {
            return reservationList.stream().toList();
        }

        /**
         * Finds a customer by ID.
         *
         * @param id customer ID
         * @return the customer, or empty
         */
        public Optional<Customer> customer(int id) {
            return customerList.stream().filter(c -> c.getId() == id).findFirst();
        }

        /**
         * Finds a customer by e-mail address. Addresses are compared by {@link Customer#emailKey(String)}, which
         * ignores case.
         *
         * @param email the address
         * @return the customer, or empty
         */
        public Optional<Customer> customerByEmail(String email) {
            String key = Customer.emailKey(email);
            return customerList.stream().filter(c -> Customer.emailKey(c.getEmail()).equals(key)).findFirst();
        }

        /**
         * Finds a reservation by ID.
         *
         * @param id reservation ID
         * @return the reservation, or empty
         */
        public Optional<Reservation> reservation(int id) {
            return reservationList.stream().filter(r -> r.getReservationId() == id).findFirst();
        }
    }

    /** A view that can also stage changes. Changes are applied to copies of the lists. */
    public static final class Transaction extends View {
        private LinkedList<Customer> newCustomers;
        private LinkedList<Reservation> newReservations;

        /**
         * Starts a transaction over the current lists.
         *
         * @param customers the customers
         * @param reservations the reservations
         */
        Transaction(LinkedList<Customer> customers, LinkedList<Reservation> reservations) {
            super(customers, reservations);
        }

        /**
         * Returns the next free customer ID, based on the data at the start of the transaction.
         *
         * @return highest ID plus one, or 1 if there are no customers
         */
        public int nextCustomerId() {
            return customerList.stream().mapToInt(Customer::getId).max().orElse(0) + 1;
        }

        /**
         * Returns the next free reservation ID, based on the data at the start of the transaction.
         *
         * @return highest ID plus one, or 1001 if there are no reservations
         */
        public int nextReservationId() {
            return reservationList.stream().mapToInt(Reservation::getReservationId).max().orElse(1000) + 1;
        }

        /**
         * Adds the customer, or replaces the one with the same ID.
         *
         * @param customer the customer
         */
        public void save(Customer customer) {
            if (newCustomers == null) {
                newCustomers = new LinkedList<>(customerList);
            }
            upsert(newCustomers, customer, c -> c.getId() == customer.getId());
        }

        /**
         * Adds the reservation, or replaces the one with the same ID.
         *
         * @param reservation the reservation
         */
        public void save(Reservation reservation) {
            saveAll(List.of(reservation));
        }

        /**
         * Adds or replaces several reservations. No overlap check is made here.
         *
         * @param items the reservations
         */
        public void saveAll(List<Reservation> items) {
            if (newReservations == null) {
                newReservations = new LinkedList<>(reservationList);
            }
            for (Reservation item : items) {
                upsert(newReservations, item, r -> r.getReservationId() == item.getReservationId());
            }
        }

        /**
         * Replaces the first matching element, or appends the item if none matches.
         *
         * @param <T> type of the elements
         * @param list the list to change
         * @param item the new element
         * @param same tells whether an existing element is the one to replace
         */
        private static <T> void upsert(LinkedList<T> list, T item, java.util.function.Predicate<T> same) {
            int index = 0;
            for (T existing : list) {
                if (same.test(existing)) {
                    list.set(index, item);
                    return;
                }
                index++;
            }
            list.add(item);
        }
    }

    // ---- loading: any unreadable or inconsistent file stops the start-up; nothing is overwritten ----

    /**
     * Reads and parses one data file.
     *
     * @param <T> type of the content
     * @param name file name inside the data directory
     * @param type class to parse into
     * @return the content, or empty if the file does not exist
     * @throws StoreException if the file cannot be read or parsed, or contains only {@code null}
     */
    private <T> Optional<T> load(String name, Class<T> type) {
        Path file = directory.resolve(name);
        if (Files.notExists(file)) {
            return Optional.empty();
        }
        try {
            T value = mapper.readValue(Files.readAllBytes(file), type);
            if (value == null) {
                throw corrupt(name, null);
            }
            return Optional.of(value);
        } catch (IOException e) {
            throw corrupt(name, e);
        }
    }

    /**
     * Builds the exception for an unusable data file.
     *
     * @param name file name
     * @param cause the underlying problem, may be {@code null}
     * @return the exception, to be thrown by the caller
     */
    private StoreException corrupt(String name, Throwable cause) {
        return new StoreException("Corrupt data file " + directory.resolve(name)
                + ". Fix or restore it before starting; it has not been modified.", cause);
    }

    /**
     * Verifies a condition on loaded data.
     *
     * @param condition what must hold
     * @param message description used if it does not
     * @throws IllegalArgumentException if the condition is false
     */
    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }

    /**
     * Loads and validates the catalog, writing the default catalog first if there is no file.
     *
     * @return the catalog
     * @throws StoreException if the file is corrupt or the default cannot be saved
     */
    private Catalog loadCatalog() {
        Optional<Records.CatalogFile> file = load(CATALOG, Records.CatalogFile.class);
        if (file.isEmpty()) {
            Catalog seed = Catalog.seed();
            persist(CATALOG, toFile(seed));
            return seed;
        }
        try {
            check(file.get().version() == VERSION, "version");
            Set<Integer> ids = new HashSet<>();
            List<Pitch> pitches = new ArrayList<>();
            for (Records.PitchRecord p : file.get().pitches()) {
                check(ids.add(p.id()), "duplicate pitch");
                pitches.add(switch (p.kind()) {
                    case "football" -> new FootballPitch(p.id(), p.hourlyRate(), p.capacity());
                    case "padel-indoor" -> new PadelCourt(p.id(), p.hourlyRate(), true);
                    case "padel-outdoor" -> new PadelCourt(p.id(), p.hourlyRate(), false);
                    default -> throw new IllegalArgumentException("unknown pitch kind");
                });
            }
            Set<String> codes = new HashSet<>();
            List<EquipmentOffer> offers = new ArrayList<>();
            for (Records.EquipmentRecord e : file.get().equipment()) {
                check(codes.add(e.code()) && e.hourlyRate().signum() > 0, "equipment");
                offers.add(new EquipmentOffer(e.code(), Sport.valueOf(e.sport()), e.hourlyRate()));
            }
            check(!pitches.isEmpty(), "no pitches");
            return new Catalog(List.copyOf(pitches), List.copyOf(offers));
        } catch (RuntimeException e) {
            throw corrupt(CATALOG, e);
        }
    }

    /**
     * Loads the customers and rejects duplicate IDs or addresses.
     *
     * @return the customers, empty if there is no file
     * @throws StoreException if the file is corrupt
     */
    private LinkedList<Customer> loadCustomers() {
        Optional<Records.CustomersFile> file = load(CUSTOMERS, Records.CustomersFile.class);
        LinkedList<Customer> list = new LinkedList<>();
        if (file.isEmpty()) {
            // A missing customer file next to existing reservations means lost data.
            return list;
        }
        try {
            check(file.get().version() == VERSION, "version");
            Set<Integer> ids = new HashSet<>();
            Set<String> emails = new HashSet<>();
            for (Records.CustomerRecord c : file.get().customers()) {
                check(ids.add(c.id()) && emails.add(c.email().toLowerCase(java.util.Locale.ROOT)),
                        "duplicate customer");
                list.add(new Customer(c.name(), c.id(), c.email(), c.passwordHash(), c.role(), c.demo(),
                        c.createdAt()));
            }
            return list;
        } catch (RuntimeException e) {
            throw corrupt(CUSTOMERS, e);
        }
    }

    /**
     * Loads the reservations and links them to customers and pitches, using the rates stored with each reservation.
     * Requires the catalog and customers to be loaded.
     *
     * @return the reservations, empty if there is no file
     * @throws StoreException if the file is corrupt, refers to unknown data or contains overlapping confirmed
     *     reservations
     */
    private LinkedList<Reservation> loadReservations() {
        Optional<Records.ReservationsFile> file = load(RESERVATIONS, Records.ReservationsFile.class);
        LinkedList<Reservation> list = new LinkedList<>();
        if (file.isEmpty()) {
            return list;
        }
        try {
            check(file.get().version() == VERSION, "version");
            Map<Integer, Customer> byId = new HashMap<>();
            customers.forEach(c -> byId.put(c.getId(), c));
            Set<Integer> ids = new HashSet<>();
            for (Records.ReservationRecord r : file.get().reservations()) {
                check(ids.add(r.id()), "duplicate reservation");
                Customer customer = byId.get(r.customerId());
                check(customer != null, "reservation without customer");
                Pitch pitch = catalog.pitch(r.pitchId())
                        .orElseThrow(() -> new IllegalArgumentException("unknown pitch"))
                        .withRate(r.pitchRate());
                List<Equipment> rentals = r.equipment().stream()
                        .map(e -> new Equipment(e.code(), e.hourlyRate(), r.hours(), e.quantity()))
                        .toList();
                Reservation reservation = new Reservation(r.id(), customer, pitch, r.date(), r.startHour(),
                        r.hours(), rentals, r.status(), r.createdAt(), r.cancelledAt());
                // The no-double-booking rule is re-checked on load, so a hand-edited file cannot break it.
                if (reservation.isConfirmed()) {
                    check(list.stream().noneMatch(o -> o.isConfirmed()
                            && o.overlaps(r.pitchId(), r.date(), r.startHour(), r.hours())), "overlap");
                }
                list.add(reservation);
            }
            return list;
        } catch (RuntimeException e) {
            throw corrupt(RESERVATIONS, e);
        }
    }

    // ---- saving ----

    /**
     * Serializes an object to JSON and writes it to a data file.
     *
     * @param name file name
     * @param content the object to save
     * @throws StoreException if serializing or writing fails
     */
    private void persist(String name, Object content) {
        try {
            writer.write(directory.resolve(name), mapper.writeValueAsBytes(content));
        } catch (IOException e) {
            throw new StoreException("Could not save " + name, e);
        }
    }

    /**
     * Converts the catalog to its stored shape.
     *
     * @param catalog the catalog
     * @return the file content
     */
    private static Records.CatalogFile toFile(Catalog catalog) {
        return new Records.CatalogFile(VERSION,
                catalog.pitches().stream().map(p -> new Records.PitchRecord(p.getFacilityID(), p.getKind(),
                        p.getHourlyRate(), p instanceof FootballPitch f ? f.getCapacity() : null)).toList(),
                catalog.equipment().stream().map(e -> new Records.EquipmentRecord(e.code(), e.sport().name(),
                        e.hourlyRate())).toList());
    }

    /**
     * Converts the customers to their stored shape.
     *
     * @param list the customers
     * @return the file content
     */
    private static Records.CustomersFile toFile(LinkedList<Customer> list) {
        return new Records.CustomersFile(VERSION, list.stream()
                .map(c -> new Records.CustomerRecord(c.getId(), c.getName(), c.getEmail(), c.getPasswordHash(),
                        c.getRole(), c.isDemo(), c.getCreatedAt()))
                .toList());
    }

    /**
     * Converts the reservations to their stored shape; customers and pitches are stored by ID.
     *
     * @param list the reservations
     * @return the file content
     */
    private static Records.ReservationsFile toReservationsFile(LinkedList<Reservation> list) {
        return new Records.ReservationsFile(VERSION, list.stream()
                .map(r -> new Records.ReservationRecord(r.getReservationId(),
                        r.getReservationCustomer().getId(), r.getReservedPitch().getFacilityID(),
                        r.getReservedPitch().getHourlyRate(), r.getDate(), r.getStartHour(), r.getTime(),
                        r.getEquipment().stream().map(e -> new Records.RentalRecord(e.getType(),
                                e.getHourlyRate(), e.getQuantity())).toList(),
                        r.getStatus(), r.getCreatedAt(), r.getCancelledAt()))
                .toList());
    }
}
