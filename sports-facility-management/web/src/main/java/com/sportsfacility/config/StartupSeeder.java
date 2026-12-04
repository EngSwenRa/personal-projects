package com.sportsfacility.config;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Random;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

import com.sportsfacility.domain.Customer;
import com.sportsfacility.domain.DuplicateCustomerException;
import com.sportsfacility.domain.Equipment;
import com.sportsfacility.domain.Pitch;
import com.sportsfacility.domain.Reservation;
import com.sportsfacility.domain.ReservationStatus;
import com.sportsfacility.domain.Role;
import com.sportsfacility.service.AccountService;
import com.sportsfacility.service.BookingService;
import com.sportsfacility.store.DataStore;
import com.sportsfacility.store.EquipmentOffer;

/** Runs before the web server accepts requests. */
@Component
public class StartupSeeder implements SmartInitializingSingleton {
    public static final String DEMO_ADMIN_EMAIL = "admin@demo.example";
    public static final String DEMO_ADMIN_PASSWORD = "DemoAdmin#2026";
    public static final String DEMO_CUSTOMER_EMAIL = "customer@demo.example";
    public static final String DEMO_CUSTOMER_PASSWORD = "DemoCustomer#2026";

    private final AppProperties properties;
    private final AccountService accounts;
    private final DataStore store;
    private final Clock clock;

    public StartupSeeder(AppProperties properties, AccountService accounts, DataStore store, Clock clock) {
        this.properties = properties;
        this.accounts = accounts;
        this.store = store;
        this.clock = clock;
    }

    @Override
    public void afterSingletonsInstantiated() {
        boolean email = !properties.adminEmail().isBlank();
        boolean password = !properties.adminPassword().isEmpty();
        if (email != password) {
            throw new IllegalStateException("Set both ADMIN_EMAIL and ADMIN_PASSWORD, or neither");
        }
        if (email) {
            accounts.ensureAdmin(properties.adminEmail(), properties.adminPassword());
        }
        if (properties.demoMode()) {
            seedDemo();
        }
    }

    private void seedDemo() {
        demoAccount("Demo Admin", DEMO_ADMIN_EMAIL, DEMO_ADMIN_PASSWORD, Role.ADMIN);
        Customer main = demoAccount("عميل تجريبي", DEMO_CUSTOMER_EMAIL, DEMO_CUSTOMER_PASSWORD, Role.CUSTOMER);
        List<Customer> others = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            others.add(demoAccount("Sample Customer " + i, "sample" + i + "@demo.example", randomPassword(),
                    Role.CUSTOMER));
        }
        if (main == null || others.contains(null) || store.read(v -> !v.reservations().isEmpty())) {
            return;
        }
        seedReservations(main, others);
    }

    /** Returns null when the address belongs to an account that is not a demo account. */
    private Customer demoAccount(String name, String email, String password, Role role) {
        var existing = accounts.findByEmail(email);
        if (existing.isPresent()) {
            return existing.filter(Customer::isDemo).orElse(null);
        }
        try {
            return accounts.create(name, email, password, role, true);
        } catch (DuplicateCustomerException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String randomPassword() {
        byte[] random = new byte[24];
        new SecureRandom().nextBytes(random);
        return Base64.getEncoder().encodeToString(random);
    }

    /** Past and upcoming sample bookings relative to today, so that the reports have something to show. */
    private void seedReservations(Customer main, List<Customer> others) {
        Random random = new Random(7);
        LocalDate today = LocalDate.now(clock);
        store.write(tx -> {
            List<Reservation> items = new ArrayList<>();
            int id = tx.nextReservationId();
            for (int offset = -29; offset <= 5; offset++) {
                LocalDate date = today.plusDays(offset);
                int perDay = offset > 0 ? 2 : 2 + random.nextInt(4);
                for (int n = 0; n < perDay; n++) {
                    Pitch pitch = store.catalog().pitches().get(random.nextInt(store.catalog().pitches().size()));
                    int hours = 1 + random.nextInt(2);
                    int start = random.nextInt(10) < 7 ? 16 + random.nextInt(7) : BookingService.OPENING_HOUR
                            + random.nextInt(8);
                    start = Math.min(start, 24 - hours);
                    int s = start;
                    if (items.stream().anyMatch(r -> r.overlaps(pitch.getFacilityID(), date, s, hours))) {
                        continue;
                    }
                    List<Equipment> rentals = new ArrayList<>();
                    for (EquipmentOffer offer : store.catalog().equipmentFor(pitch.getSport())) {
                        if (random.nextBoolean()) {
                            rentals.add(new Equipment(offer.code(), offer.hourlyRate(), hours,
                                    1 + random.nextInt(2)));
                        }
                    }
                    Customer customer = others.get(random.nextInt(others.size()));
                    // The demo customer gets a little history and one upcoming booking.
                    if (n == 0 && (offset == 2 || (offset < 0 && offset % 11 == 0))) {
                        customer = main;
                    }
                    var created = clock.instant().plus(Math.min(offset, 0) - 1, ChronoUnit.DAYS)
                            .truncatedTo(ChronoUnit.MILLIS);
                    items.add(new Reservation(id++, customer, pitch, date, start, hours, rentals,
                            ReservationStatus.CONFIRMED, created, null));
                }
            }
            tx.saveAll(items);
            return null;
        });
    }
}
