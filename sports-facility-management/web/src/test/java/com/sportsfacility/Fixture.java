package com.sportsfacility;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Map;

import org.springframework.security.crypto.password.PasswordEncoder;

import com.sportsfacility.domain.Customer;
import com.sportsfacility.domain.DuplicateCustomerException;
import com.sportsfacility.domain.Role;
import com.sportsfacility.service.AccountService;
import com.sportsfacility.service.BookingRequest;
import com.sportsfacility.service.BookingService;
import com.sportsfacility.store.AtomicFileWriter;
import com.sportsfacility.store.DataStore;
import com.sportsfacility.store.FileWriter;

/** The services without Spring, with a cheap password encoder. */
final class Fixture {
    static final String PASSWORD = "correct-horse-battery";
    static final LocalDate TODAY = LocalDate.of(2026, 12, 4);

    static final PasswordEncoder PLAIN = new PasswordEncoder() {
        @Override
        public String encode(CharSequence raw) {
            return "plain:" + raw;
        }

        @Override
        public boolean matches(CharSequence raw, String encoded) {
            return encoded.equals(encode(raw));
        }
    };

    final MutableClock clock = new MutableClock("2026-12-04T12:00:00");
    final DataStore store;
    final BookingService bookings;
    final AccountService accounts;

    Fixture(Path directory) {
        this(directory, new AtomicFileWriter());
    }

    Fixture(Path directory, FileWriter writer) {
        store = new DataStore(directory, writer);
        bookings = new BookingService(store, clock);
        accounts = new AccountService(store, PLAIN, clock);
    }

    Customer customer(String email) {
        return create(email, Role.CUSTOMER);
    }

    Customer create(String email, Role role) {
        try {
            return accounts.create("Sample " + email, email, PASSWORD, role, false);
        } catch (DuplicateCustomerException e) {
            throw new IllegalStateException(e);
        }
    }

    static BookingRequest request(int pitch, LocalDate date, int start, int hours) {
        return new BookingRequest(pitch, date, start, hours, Map.of());
    }

    static BookingRequest tomorrow(int pitch, int start, int hours) {
        return request(pitch, TODAY.plusDays(1), start, hours);
    }
}
