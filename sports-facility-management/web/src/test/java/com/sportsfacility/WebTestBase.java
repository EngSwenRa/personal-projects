package com.sportsfacility;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.sportsfacility.domain.Customer;
import com.sportsfacility.domain.DuplicateCustomerException;
import com.sportsfacility.domain.Role;
import com.sportsfacility.security.AppUser;
import com.sportsfacility.security.LoginThrottle;
import com.sportsfacility.service.AccountService;
import com.sportsfacility.service.BookingService;
import com.sportsfacility.service.TicketSigner;

@SpringBootTest(properties = {"app.demo-mode=false", "app.ticket-secret=test-secret-test-secret-test-secret-123",
        "app.admin-email=boss@example.com", "app.admin-password=a-long-admin-password"})
@AutoConfigureMockMvc
@Import(WebTestBase.TestClock.class)
abstract class WebTestBase {
    static final MutableClock CLOCK = new MutableClock("2026-12-04T12:00:00");
    static final LocalDate TOMORROW = LocalDate.of(2026, 12, 5);
    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    /** One directory for the whole test run, because Spring reuses the application context between classes. */
    private static final Path directory = newDirectory();

    private static Path newDirectory() {
        try {
            return Files.createTempDirectory(Files.createDirectories(Path.of("target")), "web-data");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.data-dir", () -> directory.toString());
    }

    @TestConfiguration
    static class TestClock {
        @Bean
        @Primary
        MutableClock testClock() {
            return CLOCK;
        }
    }

    @Autowired
    MockMvc mvc;
    @Autowired
    AccountService accounts;
    @Autowired
    BookingService bookings;
    @Autowired
    TicketSigner signer;
    @Autowired
    LoginThrottle throttle;

    @BeforeEach
    void resetClock() {
        CLOCK.set("2026-12-04T12:00:00");
        throttle.reset();
        // Free every slot taken by earlier tests.
        bookings.all().stream().filter(r -> r.isConfirmed())
                .forEach(r -> bookings.cancel(r.getReservationId(), admin().getId()));
    }

    Customer newCustomer() {
        int n = SEQUENCE.incrementAndGet();
        try {
            return accounts.create("Sample " + n, "user" + n + "@example.com", Fixture.PASSWORD, Role.CUSTOMER, false);
        } catch (DuplicateCustomerException e) {
            throw new IllegalStateException(e);
        }
    }

    Customer admin() {
        return accounts.findByEmail("boss@example.com").orElseThrow();
    }

    static RequestPostProcessor as(Customer customer) {
        return user(new AppUser(customer, true));
    }
}
