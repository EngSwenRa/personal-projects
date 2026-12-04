package com.sportsfacility.service;

public class BookingException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final BookingError error;

    public BookingException(BookingError error) {
        super(error.name());
        this.error = error;
    }

    public BookingError error() {
        return error;
    }
}
