package com.sportsfacility.service;

/** Reasons for refusing a booking operation, each with the matching HTTP status code. */
public enum BookingError {
    UNKNOWN_PITCH(404), NOT_FOUND(404), INVALID_DATE(400), IN_PAST(400), INVALID_START(400), INVALID_DURATION(400),
    PAST_MIDNIGHT(400), INVALID_EQUIPMENT(400), INVALID_QUANTITY(400), LIMIT_REACHED(409), SLOT_TAKEN(409),
    TOO_LATE(409), ALREADY_CANCELLED(409);

    private final int status;

    /**
     * Associates an error with a status code.
     *
     * @param status HTTP status code
     */
    BookingError(int status) {
        this.status = status;
    }

    /**
     * Returns the HTTP status code.
     *
     * @return the status code
     */
    public int status() {
        return status;
    }

    /**
     * Returns the key of the translated message.
     *
     * @return {@code error.booking.} followed by the constant name
     */
    public String messageKey() {
        return "error.booking." + name();
    }
}
