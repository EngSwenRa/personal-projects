package com.sportsfacility.security;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.sportsfacility.domain.Customer;
import com.sportsfacility.domain.Role;

public class AppUser implements UserDetails {
    private static final long serialVersionUID = 1L;

    private final int id;
    private final String name;
    private final String email;
    private final String passwordHash;
    private final Role role;
    private final boolean enabled;

    public AppUser(Customer customer, boolean enabled) {
        this.id = customer.getId();
        this.name = customer.getName();
        this.email = customer.getEmail();
        this.passwordHash = customer.getPasswordHash();
        this.role = customer.getRole();
        this.enabled = enabled;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof AppUser user && user.id == id;
    }

    @Override
    public int hashCode() {
        return id;
    }
}
