package com.sportsfacility.security;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.sportsfacility.domain.Customer;
import com.sportsfacility.domain.Role;

/**
 * The signed-in user as seen by Spring Security: a snapshot of a customer account taken at sign-in. Two users are
 * equal if they have the same ID.
 */
public class AppUser implements UserDetails {
    private static final long serialVersionUID = 1L;

    private final int id;
    private final String name;
    private final String email;
    private final String passwordHash;
    private final Role role;
    private final boolean enabled;

    /**
     * Copies the data of a customer account.
     *
     * @param customer the account
     * @param enabled whether the account is allowed to sign in
     */
    public AppUser(Customer customer, boolean enabled) {
        this.id = customer.getId();
        this.name = customer.getName();
        this.email = customer.getEmail();
        this.passwordHash = customer.getPasswordHash();
        this.role = customer.getRole();
        this.enabled = enabled;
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
     * Returns the display name.
     *
     * @return the name
     */
    public String getName() {
        return name;
    }

    /**
     * Tells whether the user is an administrator.
     *
     * @return {@code true} for the administrator role
     */
    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    /**
     * Returns the single authority derived from the role, such as {@code ROLE_ADMIN}.
     *
     * @return the authorities of the user
     */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    /**
     * Returns the stored password hash.
     *
     * @return the password hash
     */
    @Override
    public String getPassword() {
        return passwordHash;
    }

    /**
     * Returns the sign-in name, which is the e-mail address.
     *
     * @return the e-mail address
     */
    @Override
    public String getUsername() {
        return email;
    }

    /**
     * Tells whether the account may sign in.
     *
     * @return {@code true} if enabled
     */
    @Override
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Compares users by ID.
     *
     * @param other the object to compare with
     * @return {@code true} if the other object is a user with the same ID
     */
    @Override
    public boolean equals(Object other) {
        return other instanceof AppUser user && user.id == id;
    }

    /**
     * Returns a hash code consistent with {@link #equals(Object)}.
     *
     * @return the ID
     */
    @Override
    public int hashCode() {
        return id;
    }
}
