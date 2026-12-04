package com.sportsfacility;

import static com.sportsfacility.Fixture.TODAY;
import static com.sportsfacility.Fixture.request;
import static com.sportsfacility.Fixture.tomorrow;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.sportsfacility.domain.Customer;
import com.sportsfacility.domain.Reservation;
import com.sportsfacility.domain.ReservationStatus;
import com.sportsfacility.domain.Role;
import com.sportsfacility.service.BookingError;
import com.sportsfacility.service.BookingException;
import com.sportsfacility.service.BookingRequest;
import com.sportsfacility.service.SlotState;

class BookingRulesTest {
    @TempDir
    Path directory;
    Fixture f;
    Customer ali;

    @BeforeEach
    void setUp() {
        f = new Fixture(directory);
        ali = f.customer("one@example.com");
    }

    private void rejects(BookingRequest request, BookingError error) {
        assertThatThrownBy(() -> f.bookings.book(ali.getId(), request))
                .isInstanceOfSatisfying(BookingException.class, e -> assertThat(e.error()).isEqualTo(error));
    }

    @Test
    void seedCatalog() {
        assertThat(f.store.catalog().pitches()).extracting(p -> p.getKind() + " " + p.getHourlyRate())
                .containsExactly("football 90", "padel-indoor 120", "padel-outdoor 100");
        assertThat(f.store.catalog().equipment()).extracting(e -> e.code() + " " + e.hourlyRate())
                .containsExactly("ball 10", "bibs 5", "racket 20", "padel-balls 5");
    }

    @Test
    void dateWindowIsTodayToThirtyDays() {
        rejects(request(1, TODAY.minusDays(1), 20, 1), BookingError.INVALID_DATE);
        rejects(request(1, TODAY.plusDays(31), 20, 1), BookingError.INVALID_DATE);
        rejects(request(1, null, 20, 1), BookingError.INVALID_DATE);
        f.bookings.book(ali.getId(), request(1, TODAY, 20, 1));
        f.bookings.book(ali.getId(), request(1, TODAY.plusDays(30), 20, 1));
    }

    @ParameterizedTest
    @CsvSource({"7,1,INVALID_START", "24,1,INVALID_START", "-1,1,INVALID_START", "10,0,INVALID_DURATION",
            "10,5,INVALID_DURATION", "23,2,PAST_MIDNIGHT", "21,4,PAST_MIDNIGHT"})
    void hoursAreChecked(int start, int hours, BookingError error) {
        rejects(tomorrow(1, start, hours), error);
    }

    @Test
    void mayEndExactlyAtMidnight() {
        assertThat(f.bookings.book(ali.getId(), tomorrow(1, 20, 4)).getEndHour()).isEqualTo(24);
        f.bookings.book(ali.getId(), tomorrow(2, 23, 1));
    }

    @Test
    void notInThePast() {
        rejects(request(1, TODAY, 11, 1), BookingError.IN_PAST);
        f.clock.set("2026-12-04T12:00:01");
        rejects(request(1, TODAY, 12, 1), BookingError.IN_PAST);
        f.bookings.book(ali.getId(), request(1, TODAY, 13, 1));
    }

    @Test
    void todayFollowsRiyadhTime() {
        f.clock.set("2026-12-05T00:30:00"); // still the 4th in UTC
        assertThat(f.bookings.today()).isEqualTo(TODAY.plusDays(1));
        rejects(request(1, TODAY, 20, 1), BookingError.INVALID_DATE);
    }

    @Test
    void equipmentMustMatchTheSportAndQuantity() {
        rejects(new BookingRequest(1, TODAY.plusDays(1), 10, 1, Map.of("racket", 1)), BookingError.INVALID_EQUIPMENT);
        rejects(new BookingRequest(2, TODAY.plusDays(1), 10, 1, Map.of("ball", 1)), BookingError.INVALID_EQUIPMENT);
        rejects(new BookingRequest(2, TODAY.plusDays(1), 10, 1, Map.of("nothing", 1)), BookingError.INVALID_EQUIPMENT);
        rejects(new BookingRequest(2, TODAY.plusDays(1), 10, 1, Map.of("racket", 5)), BookingError.INVALID_QUANTITY);
        rejects(new BookingRequest(2, TODAY.plusDays(1), 10, 1, Map.of("racket", -1)), BookingError.INVALID_QUANTITY);
        Reservation r = f.bookings.book(ali.getId(),
                new BookingRequest(2, TODAY.plusDays(1), 10, 2, Map.of("racket", 4, "padel-balls", 1, "ball", 0)));
        assertThat(r.calculateFee()).isEqualByComparingTo(BigDecimal.valueOf(240 + 160 + 10));
    }

    @Test
    void totalMatchesTheMockup() {
        assertThat(f.bookings.book(ali.getId(), new BookingRequest(2, TODAY.plusDays(1), 18, 2, Map.of("racket", 1)))
                .calculateFee()).isEqualByComparingTo("280");
    }

    @Test
    void unknownPitch() {
        rejects(tomorrow(99, 10, 1), BookingError.UNKNOWN_PITCH);
    }

    @Test
    void threeUpcomingBookingsAtMost() {
        Reservation first = f.bookings.book(ali.getId(), tomorrow(1, 8, 1));
        f.bookings.book(ali.getId(), tomorrow(1, 10, 1));
        f.bookings.book(ali.getId(), tomorrow(1, 12, 1));
        rejects(tomorrow(1, 14, 1), BookingError.LIMIT_REACHED);
        f.bookings.cancel(first.getReservationId(), ali.getId());
        f.bookings.book(ali.getId(), tomorrow(1, 14, 1));
        f.clock.set("2026-12-05T13:00:00"); // all but the 14:00 one have started
        f.bookings.book(ali.getId(), request(1, TODAY.plusDays(2), 10, 1));
    }

    @Test
    void cancellingClosesTwoHoursBefore() {
        Reservation r = f.bookings.book(ali.getId(), request(1, TODAY, 20, 1));
        f.clock.set("2026-12-04T18:00:01");
        assertThatThrownBy(() -> f.bookings.cancel(r.getReservationId(), ali.getId()))
                .isInstanceOfSatisfying(BookingException.class,
                        e -> assertThat(e.error()).isEqualTo(BookingError.TOO_LATE));
        f.clock.set("2026-12-04T18:00:00");
        assertThat(f.bookings.cancel(r.getReservationId(), ali.getId()).getStatus())
                .isEqualTo(ReservationStatus.CANCELLED);
        assertThatThrownBy(() -> f.bookings.cancel(r.getReservationId(), ali.getId()))
                .hasMessage("ALREADY_CANCELLED");
    }

    @Test
    void administratorsCancelAnyBookingAndOthersCannot() {
        Customer other = f.customer("two@example.com");
        Customer admin = f.create("admin@example.com", Role.ADMIN);
        Reservation r = f.bookings.book(ali.getId(), request(1, TODAY, 13, 1));
        assertThatThrownBy(() -> f.bookings.cancel(r.getReservationId(), other.getId())).hasMessage("NOT_FOUND");
        f.clock.advance(Duration.ofHours(5));
        assertThat(f.bookings.cancel(r.getReservationId(), admin.getId()).isConfirmed()).isFalse();
    }

    @Test
    void cancelledTimeIsFreeAgain() {
        Reservation r = f.bookings.book(ali.getId(), tomorrow(1, 10, 2));
        f.bookings.cancel(r.getReservationId(), ali.getId());
        f.bookings.book(ali.getId(), tomorrow(1, 10, 2));
    }

    @Test
    void slotGridShowsPastTakenAndFree() {
        f.bookings.book(ali.getId(), request(1, TODAY, 15, 2));
        var slots = f.bookings.slots(1, TODAY);
        assertThat(slots).hasSize(16);
        assertThat(slots.get(0).state()).isEqualTo(SlotState.PAST);
        assertThat(slots).filteredOn(s -> s.state() == SlotState.TAKEN).extracting(s -> s.hour())
                .containsExactly(15, 16);
    }
}
