package com.sportsfacility.service;

import java.time.LocalDate;
import java.util.Map;

/**
 * What a customer asks for. Equipment maps a code to a quantity; zero entries are ignored.
 *
 * @param pitchId facility ID
 * @param date playing date, {@code null} if missing
 * @param startHour first hour
 * @param hours duration in hours
 * @param equipment requested quantity per equipment code
 */
public record BookingRequest(int pitchId, LocalDate date, int startHour, int hours, Map<String, Integer> equipment) {
}
