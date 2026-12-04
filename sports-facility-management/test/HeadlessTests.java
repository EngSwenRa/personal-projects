// File: HeadlessTests.java
import java.io.*;
import java.nio.file.*;

public class HeadlessTests {

    /**
     * Runs all logic tests and exits with an error code if any check fails.
     *
     * @param args not used
     * @throws Exception if a test cannot be run
     */
    public static void main(String[] args) throws Exception {
        testLinkedList();
        testModels();
        testCustomers();
        testReservationValidation();
        testSearchAndRemove();
        testFiles();
        testSafeSave();
        Check.finish("HeadlessTests");
    }

    static void testLinkedList() {
        LinkedList<String> list = new LinkedList<>();
        Check.that(list.isEmpty() && list.size() == 0 && list.getHead() == null, "new list is empty");
        Check.throwsType(IndexOutOfBoundsException.class, () -> list.get(0), "get on empty");
        Check.throwsType(IndexOutOfBoundsException.class, () -> list.remove(0), "remove on empty");
        list.add("a");
        list.add("b");
        list.add("c");
        list.add("d");
        Check.equal(4, list.size(), "size");
        Check.equal("c", list.get(2), "get");
        Check.equal("a", list.getHead().data, "head");
        Check.throwsType(IndexOutOfBoundsException.class, () -> list.get(-1), "get -1");
        Check.throwsType(IndexOutOfBoundsException.class, () -> list.get(4), "get size");
        Check.throwsType(IndexOutOfBoundsException.class, () -> list.remove(-1), "remove -1");
        Check.throwsType(IndexOutOfBoundsException.class, () -> list.remove(4), "remove size");
        Check.equal("b", list.remove(1), "remove middle");
        Check.equal("a", list.remove(0), "remove head");
        Check.equal("d", list.remove(1), "remove tail");
        list.add("e");
        Check.equal("e", list.get(1), "add after remove");
        Check.equal(2, list.size(), "final size");
    }

    static void testModels() {
        Customer ali = new Customer("Ali", 1011928, "ali@mail.com");
        Check.equal("Name: Ali | ID: 1011928 | Email: ali@mail.com", ali.toString(), "customer text");
        Customer sameId = new Customer("Other", 1011928, "o@mail.com");
        Check.that(ali.equals(sameId) && ali.hashCode() == sameId.hashCode(), "equal by id");
        Check.that(!ali.equals(new Customer("Ali", 2, "ali@mail.com")), "different id");
        Check.that(!ali.equals(null) && !ali.equals("Ali"), "not equal to other things");

        Check.equal("Facility ID: 1 | Hourly Rate: 50.0", new Pitch(1, 50).toString(), "pitch text");
        Pitch football = new FootballPitch(3, 90, 12);
        Check.equal("Facility ID: 3 | Hourly Rate: 90.0 | Type: Football | Capacity: 12",
                football.toString(), "football text");
        Check.equal("Facility ID: 9 | Hourly Rate: 120.0 | Type: Padel Court | Indoor: true",
                new PadelCourt(9, 120, true).toString(), "padel text");

        Equipment ball = new Equipment("Ball", 10, 1.5);
        Check.equal(15.0, ball.calculateFee(), "equipment fee");
        Check.that(ball.getType().equals("Ball") && ball.getHourlyRate() == 10
                && ball.getRentHours() == 1.5, "equipment getters");
        Check.that(ball.toString().contains("15.0 SAR"), "equipment text");

        Reservation r = new Reservation(2026001, ali, football, 2);
        Check.equal(2, r.getTime(), "time");
        Check.equal("Res ID: 2026001 | Customer: Ali | " + football + " | Hours: 2 | Fee: 180.0 SAR",
                r.toString(), "reservation text");
        String text = r.getConfirmationText();
        Check.that(text.contains("Reservation ID : 2026001") && text.contains("Customer ID    : 1011928")
                && text.contains("Duration       : 2 hours") && text.contains("Total Fee      : 180.0 SAR"),
                "confirmation text");

        PrintStream old = System.out;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        System.setOut(new PrintStream(bytes));
        football.display();
        r.display();
        System.setOut(old);
        Check.equal(football + System.lineSeparator() + r + System.lineSeparator(),
                bytes.toString(), "display prints toString");
    }

    static void testCustomers() throws Exception {
        ReservationSystem s = new ReservationSystem();
        Check.that(s.displayAllCustomers().contains("=== ALL CUSTOMERS ===")
                && s.displayAllCustomers().contains("(no customers)"), "empty customers text");
        s.addCustomer(new Customer("Ali", 1, "a@x"));
        Check.throwsType(DuplicateCustomerException.class,
                () -> s.addCustomer(new Customer("Bob", 1, "b@x")), "duplicate customer");
        Check.equal(1, s.getCustomerCount(), "duplicate not added");
        Check.equal("Ali", s.searchCustomer(1).getName(), "search customer");
        Check.that(s.searchCustomer(2) == null, "missing customer");
        Check.that(!s.removeCustomer(2), "remove missing customer");
        Check.that(s.displayAll().contains("Name: Ali | ID: 1 | Email: a@x"), "display all");
    }

    // Each bad input must give null, set an error and add nothing
    static void expectRejected(ReservationSystem s, String id, Customer c, Pitch p, int hours, String name) {
        int before = s.getReservationCount();
        Reservation r = s.addReservation(id, c, p, hours);
        Check.that(r == null && s.getLastError() != null && s.getReservationCount() == before, name);
    }

    static void testReservationValidation() throws Exception {
        ReservationSystem s = new ReservationSystem();
        Customer ali = new Customer("Ali", 1, "a@x");
        s.addCustomer(ali);
        Pitch p = new FootballPitch(3, 90, 12);
        Check.that(s.addReservation(" 10 ", ali, p, 2) != null && s.getLastError() == null, "valid");
        expectRejected(s, null, ali, p, 2, "null id");
        expectRejected(s, "", ali, p, 2, "empty id");
        expectRejected(s, "   ", ali, p, 2, "blank id");
        expectRejected(s, "abc", ali, p, 2, "text id");
        expectRejected(s, "99999999999", ali, p, 2, "too big id");
        expectRejected(s, "0", ali, p, 2, "zero id");
        expectRejected(s, "-4", ali, p, 2, "negative id");
        expectRejected(s, "10", ali, p, 2, "duplicate id");
        expectRejected(s, "11", null, p, 2, "null customer");
        expectRejected(s, "11", new Customer("Zed", 99, "z@x"), p, 2, "unknown customer");
        expectRejected(s, "11", ali, null, 2, "null pitch");
        expectRejected(s, "11", ali, p, 0, "zero hours");
        expectRejected(s, "11", ali, p, -1, "negative hours");
        expectRejected(s, "11", ali, new Pitch(1, 0), 2, "zero rate");
        expectRejected(s, "11", ali, new Pitch(1, -5), 2, "negative rate");
        expectRejected(s, "11", ali, new Pitch(1, Double.NaN), 2, "NaN rate");
        expectRejected(s, "11", ali, new Pitch(1, Double.POSITIVE_INFINITY), 2, "infinite rate");
        Check.that(s.addReservation("11", ali, p, 1) != null && s.getLastError() == null,
                "error cleared after success");
    }

    static void testSearchAndRemove() throws Exception {
        ReservationSystem s = new ReservationSystem();
        Check.that(s.searchReservation(1) == null, "search empty");
        Check.that(s.displayAllReservations().contains("(no reservations)"), "empty reservations text");
        Customer a = new Customer("A", 1, "a@x");
        Customer b = new Customer("B", 2, "b@x");
        s.addCustomer(a);
        s.addCustomer(b);
        for (int i = 1; i <= 2000; i++) {
            // pattern A, A, B, B so that matching reservations are next to each other
            Customer owner = ((i - 1) / 2 % 2 == 0) ? a : b;
            s.addReservation(String.valueOf(i), owner, new Pitch(1, 10), 1);
        }
        Check.equal(2000, s.getReservationCount(), "2000 added");
        Check.equal(1, s.searchReservation(1).getReservationId(), "find first");
        Check.equal(1000, s.searchReservation(1000).getReservationId(), "find middle");
        Check.equal(2000, s.searchReservation(2000).getReservationId(), "find last");
        Check.that(s.searchReservation(2001) == null, "find missing");
        Check.that(s.removeReservation(1000), "remove reservation");
        Check.that(!s.removeReservation(1000) && s.searchReservation(1000) == null, "removed once");
        Check.that(s.removeCustomer(1), "remove customer");
        Check.equal(1, s.getCustomerCount(), "one customer left");
        Check.equal(999, s.getReservationCount(), "cascade count"); // 1000 of B, minus ID 1000
        boolean onlyB = true;
        for (int i = 1; i <= 2000; i++) {
            Reservation r = s.searchReservation(i);
            if (r != null && !r.getReservationCustomer().equals(b)) {
                onlyB = false;
            }
        }
        Check.that(onlyB, "only B reservations remain");
        Check.that(s.getCustomerReservationsText(b).contains("Res ID: 3 |"), "customer text");
        s.removeCustomer(2);
        Check.that(s.getReservationCount() == 0 && s.getCustomerCount() == 0, "all removed");
    }

    static void testFiles() throws Exception {
        Path dir = Files.createTempDirectory("sfms");
        String cf = dir.resolve("customers.dat").toString();
        String rf = dir.resolve("reservations.dat").toString();

        ReservationSystem s = new ReservationSystem();
        s.saveToFile(cf, rf);
        s.loadFromFile(cf, rf);
        Check.equal(0, s.getCustomerCount(), "empty round trip");

        Customer a = new Customer("Ali", 1, "a@x");
        s.addCustomer(a);
        s.addCustomer(new Customer("Sara", 2, "s@x"));
        s.addReservation("10", a, new FootballPitch(3, 90, 12), 2);
        s.addReservation("11", s.searchCustomer(2), new PadelCourt(9, 120, true), 3);
        s.saveToFile(cf, rf);

        ReservationSystem loaded = new ReservationSystem();
        loaded.loadFromFile(cf, rf);
        Check.equal(s.displayAll(), loaded.displayAll(), "round trip");
        Check.that(loaded.searchReservation(11).getReservedPitch() instanceof PadelCourt, "subtype kept");
        loaded.removeCustomer(1);
        Check.equal(1, loaded.getReservationCount(), "cascade after load");

        // Failed loads must leave the current data alone
        ReservationSystem other = new ReservationSystem();
        other.addCustomer(new Customer("Keep", 7, "keep@x"));
        other.addReservation("70", other.searchCustomer(7), new Pitch(1, 5), 1);
        String before = other.displayAll();
        String missing = dir.resolve("none.dat").toString();
        Check.throwsType(IOException.class, () -> other.loadFromFile(missing, rf), "missing customers");
        Check.throwsType(IOException.class, () -> other.loadFromFile(cf, missing), "missing reservations");

        String bad = dir.resolve("bad.dat").toString();
        Files.writeString(Path.of(bad), "this is not an object file");
        Check.throwsType(IOException.class, () -> other.loadFromFile(bad, rf), "corrupt customers");
        Check.throwsType(IOException.class, () -> other.loadFromFile(cf, bad), "corrupt reservations");

        byte[] all = Files.readAllBytes(Path.of(rf));
        Files.write(Path.of(bad), java.util.Arrays.copyOf(all, all.length / 2));
        Check.throwsType(IOException.class, () -> other.loadFromFile(cf, bad), "truncated file");

        Check.throwsType(IOException.class, () -> other.loadFromFile(rf, cf), "swapped files");

        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(bad))) {
            out.writeInt(-1);
        }
        Check.throwsType(IOException.class, () -> other.loadFromFile(bad, rf), "negative count");
        Check.equal(before, other.displayAll(), "data unchanged after failed loads");

        String noFolder = dir.resolve("no/such/c.dat").toString();
        Check.throwsType(IOException.class, () -> other.saveToFile(noFolder, rf), "save failure");

        for (File f : dir.toFile().listFiles()) {
            f.delete();
        }
        Files.delete(dir);
    }

    /**
     * Checks that a failed save leaves both files as they were and that backups are never overwritten.
     *
     * @throws Exception if the temporary files cannot be used
     */
    static void testSafeSave() throws Exception {
        Path dir = Files.createTempDirectory("sfms-safe");
        Path c = dir.resolve("customers.dat");
        Path r = dir.resolve("reservations.dat");
        String cf = c.toString();
        String rf = r.toString();

        ReservationSystem old = new ReservationSystem();
        old.addCustomer(new Customer("Old", 1, "old@x"));
        old.saveToFile(cf, rf);
        byte[] oldCustomers = Files.readAllBytes(c);
        byte[] oldReservations = Files.readAllBytes(r);

        // The reservations file cannot be moved into place after the customers file already was
        ReservationSystem failing = new ReservationSystem() {
            /**
             * Fails when the reservations file is moved into place.
             *
             * @param source the file to move
             * @param target the file to replace
             * @throws IOException for the reservations file, or if the move fails
             */
            @Override
            void moveFile(Path source, Path target) throws IOException {
                if (target.getFileName().toString().equals("reservations.dat")) {
                    throw new IOException("simulated");
                }
                super.moveFile(source, target);
            }
        };
        failing.addCustomer(new Customer("New", 2, "new@x"));
        Check.throwsType(IOException.class, () -> failing.saveToFile(cf, rf), "failed second move");
        Check.that(java.util.Arrays.equals(oldCustomers, Files.readAllBytes(c)), "customers restored");
        Check.that(java.util.Arrays.equals(oldReservations, Files.readAllBytes(r)), "reservations kept");
        Check.equal(2, dir.toFile().list().length, "no temporary files after failed move");

        // Without earlier files, a half-saved pair is removed
        Files.delete(c);
        Files.delete(r);
        Check.throwsType(IOException.class, () -> failing.saveToFile(cf, rf), "failed first save");
        Check.equal(0, dir.toFile().list().length, "no half-saved pair");

        // The second file cannot be written at all
        old.saveToFile(cf, rf);
        oldCustomers = Files.readAllBytes(c);
        String noFolder = dir.resolve("no/such/r.dat").toString();
        Check.throwsType(IOException.class, () -> failing.saveToFile(cf, noFolder), "second write fails");
        Check.that(java.util.Arrays.equals(oldCustomers, Files.readAllBytes(c)), "customers untouched");
        Files.delete(r);
        Files.createDirectory(r);
        Check.throwsType(IOException.class, () -> failing.saveToFile(cf, rf), "target is a folder");
        Check.that(java.util.Arrays.equals(oldCustomers, Files.readAllBytes(c)), "customers still untouched");
        Check.equal(2, dir.toFile().list().length, "no temporary files after failed write");
        Files.delete(r);

        // Backups never overwrite each other
        Path first = ReservationSystem.backupFile(cf);
        Path second = ReservationSystem.backupFile(cf);
        Check.that(!first.equals(second), "two backups");
        Check.that(java.util.Arrays.equals(oldCustomers, Files.readAllBytes(first))
                && java.util.Arrays.equals(oldCustomers, Files.readAllBytes(second)), "backup contents");

        for (File f : dir.toFile().listFiles()) {
            f.delete();
        }
        Files.delete(dir);
    }
}
