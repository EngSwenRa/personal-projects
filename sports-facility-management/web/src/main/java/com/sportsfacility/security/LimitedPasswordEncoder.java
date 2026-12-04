package com.sportsfacility.security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.sportsfacility.service.PasswordPolicy;

/** BCrypt password encoder with cost 12 that never accepts input longer than BCrypt can read. */
public class LimitedPasswordEncoder implements PasswordEncoder {
    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder(12);

    /**
     * Hashes a password.
     *
     * @param raw the plain password
     * @return the BCrypt hash
     * @throws IllegalArgumentException if the password is longer than 72 UTF-8 bytes
     */
    @Override
    public String encode(CharSequence raw) {
        if (!PasswordPolicy.shortEnough(raw.toString())) {
            throw new IllegalArgumentException("Password is longer than 72 bytes");
        }
        return bcrypt.encode(raw);
    }

    /**
     * Checks a password against a stored hash.
     *
     * @param raw the plain password, may be {@code null}
     * @param encoded the stored BCrypt hash
     * @return {@code true} if the password is not {@code null}, is short enough and matches the hash
     */
    @Override
    public boolean matches(CharSequence raw, String encoded) {
        return raw != null && PasswordPolicy.shortEnough(raw.toString()) && bcrypt.matches(raw, encoded);
    }
}
