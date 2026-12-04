package com.sportsfacility.service;

/** Unchecked exception raised when a booking rule is broken. */
public class BookingException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final BookingError error;

    /**
     * Creates the exception.
     *
     * @param error the broken rule
     */
    public BookingException(BookingError error) {
        super(error.name());
        this.error = error;
    }

    /**
     * Returns the broken rule.
     *
     * @return the error
     */
    public BookingError error() {
        return error;
    }
}
