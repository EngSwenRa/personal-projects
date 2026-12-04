package com.sportsfacility.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

import org.springframework.stereotype.Service;

import com.sportsfacility.domain.Customer;
import com.sportsfacility.domain.Equipment;
import com.sportsfacility.domain.Pitch;
import com.sportsfacility.domain.Reservation;
import com.sportsfacility.domain.ReservationStatus;
import com.sportsfacility.domain.Role;
import com.sportsfacility.store.DataStore;
import com.sportsfacility.store.EquipmentOffer;

/** Booking rules: validating, pricing, creating, listing and cancelling reservations. */
@Service
public class BookingService {
    public static final int DAYS_AHEAD = 30;
    public static final int OPENING_HOUR = 8;
    public static final int LAST_START_HOUR = 23;
    public static final int CLOSING_HOUR = 24;
    public static final int MAX_HOURS = 4;
    public static final int MAX_QUANTITY = 4;
    public static final int MAX_FUTURE_BOOKINGS = 3;
    public static final Duration CANCEL_NOTICE = Duration.ofHours(2);

    private final DataStore store;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param store the data store
     * @param clock the application clock
     */
    public BookingService(DataStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    /**
     * Returns the current date of the application clock.
     *
     * @return today
     */
    public LocalDate today() {
        return LocalDate.now(clock);
    }

    /**
     * Returns the current date and time of the application clock.
     *
     * @return now
     */
    public LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    /**
     * Returns a pitch of the catalog.
     *
     * @param id facility ID
     * @return the pitch
     * @throws BookingException with {@code UNKNOWN_PITCH} if there is no such pitch
     */
    public Pitch pitch(int id) {
        return store.catalog().pitch(id).orElseThrow(() -> new BookingException(BookingError.UNKNOWN_PITCH));
    }

    /**
     * Validates the shape of a request (pitch, date, start, duration, not in the past, equipment) and prices it.
     * Availability is checked only when booking.
     *
     * @param request the request
     * @return the price at current rates
     * @throws BookingException if a rule is broken
     */
    public Quote quote(BookingRequest request) {
        Pitch pitch = pitch(request.pitchId());
        LocalDate today = today();
        if (request.date() == null || request.date().isBefore(today)
                || request.date().isAfter(today.plusDays(DAYS_AHEAD))) {
            throw new BookingException(BookingError.INVALID_DATE);
        }
        if (request.startHour() < OPENING_HOUR || request.startHour() > LAST_START_HOUR) {
            throw new BookingException(BookingError.INVALID_START);
        }
        if (request.hours() < 1 || request.hours() > MAX_HOURS) {
            throw new BookingException(BookingError.INVALID_DURATION);
        }
        if (request.startHour() + request.hours() > CLOSING_HOUR) {
            throw new BookingException(BookingError.PAST_MIDNIGHT);
        }
        if (request.date().atTime(request.startHour(), 0).isBefore(now())) {
            throw new BookingException(BookingError.IN_PAST);
        }
        return price(pitch, request.hours(), request.equipment());
    }

    /**
     * Prices a selection without looking at dates. The duration is not validated here.
     *
     * @param pitch the pitch
     * @param hours duration in hours
     * @param selection requested quantity per equipment code; {@code null} and zero quantities are ignored
     * @return the quote, with equipment in catalog order
     * @throws BookingException with {@code INVALID_EQUIPMENT} for a code not offered for the sport, or {@code
     *     INVALID_QUANTITY} for a quantity outside 0 to {@value #MAX_QUANTITY}
     */
    public Quote price(Pitch pitch, int hours, Map<String, Integer> selection) {
        List<EquipmentOffer> offers = store.catalog().equipmentFor(pitch.getSport());
        for (Map.Entry<String, Integer> entry : selection.entrySet()) {
            int quantity = entry.getValue() == null ? 0 : entry.getValue();
            if (quantity == 0) {
                continue;
            }
            if (offers.stream().noneMatch(o -> o.code().equals(entry.getKey()))) {
                throw new BookingException(BookingError.INVALID_EQUIPMENT);
            }
            if (quantity < 0 || quantity > MAX_QUANTITY) {
                throw new BookingException(BookingError.INVALID_QUANTITY);
            }
        }
        List<Equipment> rentals = new ArrayList<>();
        for (EquipmentOffer offer : offers) {
            Integer quantity = selection.get(offer.code());
            if (quantity != null && quantity > 0) {
                rentals.add(new Equipment(offer.code(), offer.hourlyRate(), hours, quantity));
            }
        }
        BigDecimal pitchFee = pitch.getHourlyRate().multiply(BigDecimal.valueOf(hours));
        BigDecimal total = rentals.stream().map(Equipment::calculateFee).reduce(pitchFee, BigDecimal::add);
        return new Quote(pitch, hours, List.copyOf(rentals), pitchFee, total);
    }

    /**
     * Checks and inserts under one exclusive lock, so two requests can never take the same hour.
     *
     * @param customerId ID of the booking customer
     * @param request what is asked for
     * @return the saved reservation
     * @throws BookingException if the request is invalid, the customer is unknown, the limit of upcoming bookings is
     *     reached or the time is taken
     * @throws com.sportsfacility.store.StoreException if the reservation cannot be saved
     */
    public Reservation book(int customerId, BookingRequest request) {
        return store.write(tx -> {
            Quote quote = quote(request);
            Customer customer = tx.customer(customerId)
                    .orElseThrow(() -> new BookingException(BookingError.NOT_FOUND));
            LocalDateTime now = now();
            // Only confirmed bookings that have not started yet count towards the limit.
            long upcoming = tx.reservations().stream()
                    .filter(r -> r.isConfirmed() && r.getReservationCustomer().equals(customer)
                            && r.getStart().isAfter(now))
                    .count();
            if (upcoming >= MAX_FUTURE_BOOKINGS) {
                throw new BookingException(BookingError.LIMIT_REACHED);
            }
            // Overlap check against confirmed bookings only; cancelled ones free their hours.
            if (tx.reservations().stream().anyMatch(r -> r.isConfirmed()
                    && r.overlaps(request.pitchId(), request.date(), request.startHour(), request.hours()))) {
                throw new BookingException(BookingError.SLOT_TAKEN);
            }
            Reservation reservation = new Reservation(tx.nextReservationId(), customer, quote.pitch(),
                    request.date(), request.startHour(), request.hours(), quote.equipment(),
                    ReservationStatus.CONFIRMED, clock.instant(), null);
            tx.save(reservation);
            return reservation;
        });
    }

    /**
     * Describes every start hour of a day for one pitch.
     *
     * @param pitchId facility ID
     * @param date the day
     * @return one slot per hour from opening to the last start, marked past, taken or free
     */
    public List<Slot> slots(int pitchId, LocalDate date) {
        LocalDateTime now = now();
        List<Reservation> taken = store.read(v -> v.reservations().stream()
                .filter(r -> r.isConfirmed() && r.getReservedPitch().getFacilityID() == pitchId
                        && r.getDate().equals(date))
                .toList());
        return IntStream.rangeClosed(OPENING_HOUR, LAST_START_HOUR).mapToObj(hour -> {
            if (date.atTime(hour, 0).isBefore(now)) {
                return new Slot(hour, SlotState.PAST);
            }
            boolean busy = taken.stream().anyMatch(r -> r.overlaps(pitchId, date, hour, 1));
            return new Slot(hour, busy ? SlotState.TAKEN : SlotState.FREE);
        }).toList();
    }

    /**
     * Returns the reservation if the viewer owns it or is an administrator.
     *
     * @param reservationId reservation ID
     * @param viewerId ID of the viewing customer
     * @return the reservation, or empty if it does not exist or may not be seen
     */
    public Optional<Reservation> visibleTo(int reservationId, int viewerId) {
        return store.read(v -> v.customer(viewerId).flatMap(viewer -> v.reservation(reservationId)
                .filter(r -> viewer.getRole() == Role.ADMIN || r.getReservationCustomer().equals(viewer))));
    }

    /**
     * Lists the reservations of one customer, earliest first.
     *
     * @param customerId customer ID
     * @return the reservations, including cancelled ones
     */
    public List<Reservation> forCustomer(int customerId) {
        return store.read(v -> v.reservations().stream()
                .filter(r -> r.getReservationCustomer().getId() == customerId)
                .sorted(Comparator.comparing(Reservation::getStart))
                .toList());
    }

    /**
     * Lists all reservations, latest first.
     *
     * @return the reservations
     */
    public List<Reservation> all() {
        return store.read(v -> v.reservations().stream()
                .sorted(Comparator.comparing(Reservation::getStart).reversed())
                .toList());
    }

    /**
     * Tells whether a reservation may be cancelled now.
     *
     * @param reservation the reservation
     * @param admin whether the actor is an administrator
     * @return {@code true} if it is confirmed and either the actor is an administrator or at least the notice period
     *     remains before the start
     */
    public boolean canCancel(Reservation reservation, boolean admin) {
        return reservation.isConfirmed()
                && (admin || !now().isAfter(reservation.getStart().minus(CANCEL_NOTICE)));
    }

    /**
     * Cancels a reservation. Owners may cancel up to two hours before the start; administrators may cancel any
     * confirmed booking.
     *
     * @param reservationId reservation ID
     * @param actorId ID of the customer who cancels
     * @return the cancelled reservation
     * @throws BookingException with {@code NOT_FOUND}, {@code ALREADY_CANCELLED} or {@code TOO_LATE}
     * @throws com.sportsfacility.store.StoreException if the change cannot be saved
     */
    public Reservation cancel(int reservationId, int actorId) {
        return store.write(tx -> {
            Customer actor = tx.customer(actorId).orElseThrow(() -> new BookingException(BookingError.NOT_FOUND));
            boolean admin = actor.getRole() == Role.ADMIN;
            Reservation reservation = tx.reservation(reservationId)
                    .filter(r -> admin || r.getReservationCustomer().equals(actor))
                    .orElseThrow(() -> new BookingException(BookingError.NOT_FOUND));
            if (!reservation.isConfirmed()) {
                throw new BookingException(BookingError.ALREADY_CANCELLED);
            }
            if (!canCancel(reservation, admin)) {
                throw new BookingException(BookingError.TOO_LATE);
            }
            Reservation cancelled = reservation.cancelled(clock.instant());
            tx.save(cancelled);
            return cancelled;
        });
    }
}
