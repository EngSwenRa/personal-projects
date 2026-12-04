package com.sportsfacility.store;

/** Unchecked exception for failures to load or save data. */
public class StoreException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception with a cause.
     *
     * @param message description of the failure
     * @param cause the underlying problem
     */
    public StoreException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Creates the exception without a cause.
     *
     * @param message description of the failure
     */
    public StoreException(String message) {
        super(message);
    }
}
