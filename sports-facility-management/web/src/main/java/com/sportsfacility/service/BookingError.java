package com.sportsfacility.service;

public enum BookingError {
    UNKNOWN_PITCH(404), NOT_FOUND(404), INVALID_DATE(400), IN_PAST(400), INVALID_START(400), INVALID_DURATION(400),
    PAST_MIDNIGHT(400), INVALID_EQUIPMENT(400), INVALID_QUANTITY(400), LIMIT_REACHED(409), SLOT_TAKEN(409),
    TOO_LATE(409), ALREADY_CANCELLED(409);

    private final int status;

    BookingError(int status) {
        this.status = status;
    }

    public int status() {
        return status;
    }

    public String messageKey() {
        return "error.booking." + name();
    }
}
