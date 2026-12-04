package com.sportsfacility.store;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.sportsfacility.domain.ReservationStatus;
import com.sportsfacility.domain.Role;

/** The shapes stored in the JSON files. */
final class Records {
    /** Prevents instantiation. */
    private Records() {
    }

    /**
     * Content of the catalog file.
     *
     * @param version format version
     * @param pitches stored pitches
     * @param equipment stored equipment offers
     */
    record CatalogFile(int version, List<PitchRecord> pitches, List<EquipmentRecord> equipment) {
    }

    /**
     * A stored pitch.
     *
     * @param id facility ID
     * @param kind kind code
     * @param hourlyRate price per hour
     * @param capacity player capacity of a football pitch, otherwise {@code null}
     */
    record PitchRecord(int id, String kind, BigDecimal hourlyRate, Integer capacity) {
    }

    /**
     * A stored equipment offer.
     *
     * @param code equipment code
     * @param sport name of the sport
     * @param hourlyRate price per item and hour
     */
    record EquipmentRecord(String code, String sport, BigDecimal hourlyRate) {
    }

    /**
     * Content of the customers file.
     *
     * @param version format version
     * @param customers stored customers
     */
    record CustomersFile(int version, List<CustomerRecord> customers) {
    }

    /**
     * A stored customer.
     *
     * @param id customer ID
     * @param name display name
     * @param email e-mail address
     * @param passwordHash hashed password
     * @param role role of the account
     * @param demo whether it is a demo account
     * @param createdAt time of creation
     */
    record CustomerRecord(int id, String name, String email, String passwordHash, Role role, boolean demo,
            Instant createdAt) {
    }

    /**
     * Content of the reservations file.
     *
     * @param version format version
     * @param reservations stored reservations
     */
    record ReservationsFile(int version, List<ReservationRecord> reservations) {
    }

    /**
     * A stored reservation.
     *
     * @param id reservation ID
     * @param customerId ID of the customer
     * @param pitchId ID of the pitch
     * @param pitchRate pitch rate agreed at booking time
     * @param date playing date
     * @param startHour first hour
     * @param hours duration
     * @param equipment rented equipment
     * @param status status
     * @param createdAt time of booking
     * @param cancelledAt time of cancellation, or {@code null}
     */
    record ReservationRecord(int id, int customerId, int pitchId, BigDecimal pitchRate, LocalDate date,
            int startHour, int hours, List<RentalRecord> equipment, ReservationStatus status, Instant createdAt,
            Instant cancelledAt) {
    }

    /**
     * A stored equipment rental; its duration equals that of the reservation.
     *
     * @param code equipment code
     * @param hourlyRate rate agreed at booking time
     * @param quantity number of items
     */
    record RentalRecord(String code, BigDecimal hourlyRate, int quantity) {
    }
}
