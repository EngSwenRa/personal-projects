package com.sportsfacility.domain;

/** Checked exception: the e-mail address (the customer's identity) is already used. */
public class DuplicateCustomerException extends Exception {
    private static final long serialVersionUID = 1L;

    public DuplicateCustomerException(String message) {
        super(message);
    }
}
