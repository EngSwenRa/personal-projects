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

    public Reservation cancelled(Instant when) {
        return new Reservation(reservationId, reservationCustomer, reservedPitch, date, startHour, time, equipment,
                ReservationStatus.CANCELLED, createdAt, when);
    }

    @Override
    public BigDecimal calculateFee() {
        BigDecimal total = getPitchFee();
        for (Equipment item : equipment) {
            total = total.add(item.calculateFee());
        }
        return total;
    }

    public BigDecimal getPitchFee() {
        return reservedPitch.getHourlyRate().multiply(BigDecimal.valueOf(time));
    }

    /** True if both use the same pitch on the same date and the ranges [start, end) intersect. */
    public boolean overlaps(int pitchId, LocalDate otherDate, int otherStart, int otherHours) {
        return reservedPitch.getFacilityID() == pitchId && date.equals(otherDate)
                && startHour < otherStart + otherHours && otherStart < startHour + time;
    }

    public int getReservationId() {
        return reservationId;
    }

    public Customer getReservationCustomer() {
        return reservationCustomer;
    }

    public Pitch getReservedPitch() {
        return reservedPitch;
    }

    public LocalDate getDate() {
        return date;
    }

    public int getStartHour() {
        return startHour;
    }

    public int getEndHour() {
        return startHour + time;
    }

    public int getTime() {
        return time;
    }

    public List<Equipment> getEquipment() {
        return equipment;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public boolean isConfirmed() {
        return status == ReservationStatus.CONFIRMED;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }

    public LocalDateTime getStart() {
        return date.atTime(startHour, 0);
    }

    public LocalDateTime getEnd() {
        return date.atStartOfDay().plusHours(getEndHour());
    }
}
