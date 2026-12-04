package com.sportsfacility.domain;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

/** A registered account. Two customers are the same if they have the same ID. */
public class Customer {
    private final String name;
    private final int id;
    private final String email;
    private final String passwordHash;
    private final Role role;
    private final boolean demo;
    private final Instant createdAt;

    /**
     * Creates a customer.
     *
     * @param name display name
     * @param id positive customer ID
     * @param email e-mail address
     * @param passwordHash hashed password
     * @param role role of the account
     * @param demo whether this is a demo account
     * @param createdAt time of creation
     * @throws NullPointerException if a reference argument is {@code null}
     * @throws IllegalArgumentException if the ID is not positive
     */
    public Customer(String name, int id, String email, String passwordHash, Role role, boolean demo,
            Instant createdAt) {
        this.name = Objects.requireNonNull(name, "name");
        if (id <= 0) {
            throw new IllegalArgumentException("Customer ID must be positive");
        }
        this.id = id;
        this.email = Objects.requireNonNull(email, "email");
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash");
        this.role = Objects.requireNonNull(role, "role");
        this.demo = demo;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    /**
     * Returns the display name.
     *
     * @return the name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the customer ID.
     *
     * @return the ID
     */
    public int getId() {
        return id;
    }

    /**
     * Returns the e-mail address.
     *
     * @return the address
     */
    public String getEmail() {
        return email;
    }

    /**
     * Returns the hashed password.
     *
     * @return the hash
     */
    public String getPasswordHash() {
        return passwordHash;
    }

    /**
     * Returns the role.
     *
     * @return the role
     */
    public Role getRole() {
        return role;
    }

    /**
     * Tells whether this is a demo account.
     *
     * @return {@code true} for demo accounts
     */
    public boolean isDemo() {
        return demo;
    }

    /**
     * Returns when the account was created.
     *
     * @return the creation time
     */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /**
     * Returns the form in which e-mail addresses are compared: two spellings name the same account exactly if their
     * keys are equal. The address is trimmed and converted to lower case, and then every character is folded through
     * upper case, so that letters sharing a capital, such as U+0131 and {@code i} or U+017F and {@code s}, count as
     * the same. Account lookup and sign-in throttling both use this key. It is only for comparing, not for storing.
     *
     * @param email the address, may be {@code null}
     * @return the comparison key, empty for {@code null}
     */
    public static String emailKey(String email) {
        if (email == null) {
            return "";
        }
        StringBuilder key = new StringBuilder(email.length());
        email.trim().toLowerCase(Locale.ROOT).codePoints()
                .forEach(c -> key.appendCodePoint(Character.toLowerCase(Character.toUpperCase(c))));
        return key.toString();
    }

    /**
     * Compares customers by ID.
     *
     * @param other the object to compare with
     * @return {@code true} if the other object is a customer with the same ID
     */
    @Override
    public boolean equals(Object other) {
        return this == other || (other instanceof Customer c && c.id == id);
    }

    /**
     * Returns a hash code based on the ID.
     *
     * @return the hash code
     */
    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }

    /**
     * Returns a short description that contains only the ID, no personal data.
     *
     * @return the text {@code Customer <id>}
     */
    @Override
    public String toString() {
        return "Customer " + id;
    }
}
