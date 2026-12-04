package com.sportsfacility.service;

import java.nio.charset.StandardCharsets;

/** At least 10 characters and at most 72 UTF-8 bytes (the limit of BCrypt). */
public final class PasswordPolicy {
    public static final int MIN_CHARACTERS = 10;
    public static final int MAX_BYTES = 72;

    private PasswordPolicy() {
    }

    public static boolean longEnough(String password) {
        return password != null && password.codePointCount(0, password.length()) >= MIN_CHARACTERS;
    }

    public static boolean shortEnough(String password) {
        return password != null && password.getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES;
    }

    public static boolean valid(String password) {
        return longEnough(password) && shortEnough(password);
    }
}
