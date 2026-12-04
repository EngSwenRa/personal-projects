package com.sportsfacility.service;

import java.time.LocalDate;
import java.util.Map;

/** What a customer asks for. Equipment maps a code to a quantity; zero entries are ignored. */
public record BookingRequest(int pitchId, LocalDate date, int startHour, int hours, Map<String, Integer> equipment) {
}
