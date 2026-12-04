package com.sportsfacility.security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.sportsfacility.service.PasswordPolicy;

/** BCrypt with cost 12 that never accepts input longer than BCrypt can read. */
public class LimitedPasswordEncoder implements PasswordEncoder {
    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder(12);

    @Override
    public String encode(CharSequence raw) {
        if (!PasswordPolicy.shortEnough(raw.toString())) {
            throw new IllegalArgumentException("Password is longer than 72 bytes");
        }
        return bcrypt.encode(raw);
    }

    @Override
    public boolean matches(CharSequence raw, String encoded) {
        return raw != null && PasswordPolicy.shortEnough(raw.toString()) && bcrypt.matches(raw, encoded);
    }
}
