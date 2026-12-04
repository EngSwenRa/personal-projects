package com.sportsfacility.domain;

import java.time.Instant;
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

    public String getName() {
        return name;
    }

    public int getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public boolean isDemo() {
        return demo;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || (other instanceof Customer c && c.id == id);
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }

    @Override
    public String toString() {
        return "Customer " + id;
    }
}
