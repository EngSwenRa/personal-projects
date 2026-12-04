package com.sportsfacility.store;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.sportsfacility.domain.ReservationStatus;
import com.sportsfacility.domain.Role;

/** The shapes stored in the JSON files. */
final class Records {
    private Records() {
    }

    record CatalogFile(int version, List<PitchRecord> pitches, List<EquipmentRecord> equipment) {
    }

    record PitchRecord(int id, String kind, BigDecimal hourlyRate, Integer capacity) {
    }

    record EquipmentRecord(String code, String sport, BigDecimal hourlyRate) {
    }

    record CustomersFile(int version, List<CustomerRecord> customers) {
    }

    record CustomerRecord(int id, String name, String email, String passwordHash, Role role, boolean demo,
            Instant createdAt) {
    }

    record ReservationsFile(int version, List<ReservationRecord> reservations) {
    }

    record ReservationRecord(int id, int customerId, int pitchId, BigDecimal pitchRate, LocalDate date,
            int startHour, int hours, List<RentalRecord> equipment, ReservationStatus status, Instant createdAt,
            Instant cancelledAt) {
    }

    record RentalRecord(String code, BigDecimal hourlyRate, int quantity) {
    }
}
