package com.sportsfacility.service;

import java.nio.charset.StandardCharsets;

/** Password rules: at least 10 characters and at most 72 UTF-8 bytes (the limit of BCrypt). */
public final class PasswordPolicy {
    public static final int MIN_CHARACTERS = 10;
    public static final int MAX_BYTES = 72;

    /** Prevents instantiation. */
    private PasswordPolicy() {
    }

    /**
     * Checks the minimum length, counted in code points.
     *
     * @param password the password, may be {@code null}
     * @return {@code true} if it is long enough
     */
    public static boolean longEnough(String password) {
        return password != null && password.codePointCount(0, password.length()) >= MIN_CHARACTERS;
    }

    /**
     * Checks the maximum length, counted in UTF-8 bytes.
     *
     * @param password the password, may be {@code null}
     * @return {@code true} if it is not {@code null} and fits
     */
    public static boolean shortEnough(String password) {
        return password != null && password.getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES;
    }

    /**
     * Checks both length rules.
     *
     * @param password the password, may be {@code null}
     * @return {@code true} if the password is acceptable
     */
    public static boolean valid(String password) {
        return longEnough(password) && shortEnough(password);
    }
}
