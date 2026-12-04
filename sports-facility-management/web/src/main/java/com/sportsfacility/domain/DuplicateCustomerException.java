package com.sportsfacility.domain;

/** Checked exception: the e-mail address (the customer's identity) is already used. */
public class DuplicateCustomerException extends Exception {
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message description of the problem
     */
    public DuplicateCustomerException(String message) {
        super(message);
    }
}
