package com.sportsfacility.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/** An immutable reservation. The pitch and equipment carry the rates agreed at booking time. */
public class Reservation implements Payable {
    private final int reservationId;
    private final Customer reservationCustomer;
    private final Pitch reservedPitch;
    private final LocalDate date;
    private final int startHour;
    private final int time;
    private final List<Equipment> equipment;
    private final ReservationStatus status;
    private final Instant createdAt;
    private final Instant cancelledAt;

    /**
     * Creates a reservation.
     *
     * @param reservationId positive reservation ID
     * @param reservationCustomer the customer who booked
     * @param reservedPitch the pitch, with the agreed rate
     * @param date playing date
     * @param startHour first hour, from 0
     * @param time duration in hours; the reservation must end by hour 24
     * @param equipment rented equipment, copied
     * @param status status of the reservation
     * @param createdAt time of booking
     * @param cancelledAt time of cancellation, {@code null} if not cancelled
     * @throws IllegalArgumentException if the ID or time range is invalid
     * @throws NullPointerException if a required argument is {@code null}
     */
    public Reservation(int reservationId, Customer reservationCustomer, Pitch reservedPitch, LocalDate date,
            int startHour, int time, List<Equipment> equipment, ReservationStatus status, Instant createdAt,
            Instant cancelledAt) {
        if (reservationId <= 0) {
            throw new IllegalArgumentException("Reservation ID must be positive");
        }
        if (startHour < 0 || time <= 0 || startHour + time > 24) {
            throw new IllegalArgumentException("Invalid time range");
        }
        this.reservationId = reservationId;
        this.reservationCustomer = Objects.requireNonNull(reservationCustomer, "customer");
        this.reservedPitch = Objects.requireNonNull(reservedPitch, "pitch");
        this.date = Objects.requireNonNull(date, "date");
        this.startHour = startHour;
        this.time = time;
        this.equipment = List.copyOf(equipment);
        this.status = Objects.requireNonNull(status, "status");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.cancelledAt = cancelledAt;
    }

    /**
     * Returns a cancelled copy of this reservation; this object is unchanged.
     *
     * @param when time of cancellation
     * @return the cancelled copy
     */
    public Reservation cancelled(Instant when) {
        return new Reservation(reservationId, reservationCustomer, reservedPitch, date, startHour, time, equipment,
                ReservationStatus.CANCELLED, createdAt, when);
    }

    /**
     * Computes the pitch fee plus the fees of all rented equipment.
     *
     * @return the total in Saudi riyals
     */
    @Override
    public BigDecimal calculateFee() {
        BigDecimal total = getPitchFee();
        for (Equipment item : equipment) {
            total = total.add(item.calculateFee());
        }
        return total;
    }

    /**
     * Computes the fee of the pitch alone.
     *
     * @return hourly rate times duration
     */
    public BigDecimal getPitchFee() {
        return reservedPitch.getHourlyRate().multiply(BigDecimal.valueOf(time));
    }

    /**
     * Tells whether this reservation uses the same pitch on the same date and the hour ranges [start, end)
     * intersect. The status is not considered; callers filter on it.
     *
     * @param pitchId facility ID of the other booking
     * @param otherDate date of the other booking
     * @param otherStart start hour of the other booking
     * @param otherHours duration of the other booking
     * @return {@code true} if the two collide
     */
    public boolean overlaps(int pitchId, LocalDate otherDate, int otherStart, int otherHours) {
        // Half-open ranges: each must start before the other ends, so back-to-back bookings do not collide.
        return reservedPitch.getFacilityID() == pitchId && date.equals(otherDate)
                && startHour < otherStart + otherHours && otherStart < startHour + time;
    }

    /**
     * Returns the reservation ID.
     *
     * @return the ID
     */
    public int getReservationId() {
        return reservationId;
    }

    /**
     * Returns the customer who booked.
     *
     * @return the customer
     */
    public Customer getReservationCustomer() {
        return reservationCustomer;
    }

    /**
     * Returns the booked pitch with the agreed rate.
     *
     * @return the pitch
     */
    public Pitch getReservedPitch() {
        return reservedPitch;
    }

    /**
     * Returns the playing date.
     *
     * @return the date
     */
    public LocalDate getDate() {
        return date;
    }

    /**
     * Returns the start hour.
     *
     * @return the hour
     */
    public int getStartHour() {
        return startHour;
    }

    /**
     * Returns the end hour, up to 24.
     *
     * @return start hour plus duration
     */
    public int getEndHour() {
        return startHour + time;
    }

    /**
     * Returns the duration.
     *
     * @return the number of hours
     */
    public int getTime() {
        return time;
    }

    /**
     * Returns the rented equipment.
     *
     * @return an unmodifiable list
     */
    public List<Equipment> getEquipment() {
        return equipment;
    }

    /**
     * Returns the status.
     *
     * @return the status
     */
    public ReservationStatus getStatus() {
        return status;
    }

    /**
     * Tells whether the reservation is confirmed.
     *
     * @return {@code true} if not cancelled
     */
    public boolean isConfirmed() {
        return status == ReservationStatus.CONFIRMED;
    }

    /**
     * Returns the time of booking.
     *
     * @return the creation time
     */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /**
     * Returns the time of cancellation.
     *
     * @return the time, or {@code null} if none is recorded
     */
    public Instant getCancelledAt() {
        return cancelledAt;
    }

    /**
     * Returns the local date and time at which play starts.
     *
     * @return the start
     */
    public LocalDateTime getStart() {
        return date.atTime(startHour, 0);
    }

    /**
     * Returns the local date and time at which play ends; hour 24 becomes midnight of the next day.
     *
     * @return the end
     */
    public LocalDateTime getEnd() {
        return date.atStartOfDay().plusHours(getEndHour());
    }
}
