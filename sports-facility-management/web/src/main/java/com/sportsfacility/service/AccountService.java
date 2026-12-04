package com.sportsfacility.service;

import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.sportsfacility.domain.Customer;
import com.sportsfacility.domain.DuplicateCustomerException;
import com.sportsfacility.domain.Role;
import com.sportsfacility.store.DataStore;

@Service
public class AccountService {
    private final DataStore store;
    private final PasswordEncoder encoder;
    private final Clock clock;

    public AccountService(DataStore store, PasswordEncoder encoder, Clock clock) {
        this.store = store;
        this.encoder = encoder;
        this.clock = clock;
    }

    public static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    public Customer register(String name, String email, String password) throws DuplicateCustomerException {
        return create(name, email, password, Role.CUSTOMER, false);
    }

    public Customer create(String name, String email, String password, Role role, boolean demo)
            throws DuplicateCustomerException {
        if (!PasswordPolicy.valid(password)) {
            throw new IllegalArgumentException("Password does not meet the policy");
        }
        String address = normalizeEmail(email);
        String hash = encoder.encode(password);
        Optional<Customer> created = store.write(tx -> {
            if (tx.customerByEmail(address).isPresent()) {
                return Optional.<Customer>empty();
            }
            Customer customer = new Customer(name.trim(), tx.nextCustomerId(), address, hash, role, demo,
                    clock.instant());
            tx.save(customer);
            return Optional.of(customer);
        });
        return created.orElseThrow(() -> new DuplicateCustomerException("E-mail already registered"));
    }

    /**
     * Makes sure the configured administrator exists. The environment is authoritative: an existing account
     * with that address gets the administrator role and the configured password.
     */
    public void ensureAdmin(String email, String password) {
        if (!PasswordPolicy.valid(password)) {
            throw new IllegalStateException("ADMIN_PASSWORD needs at least 10 characters and at most 72 bytes");
        }
        String address = normalizeEmail(email);
        Optional<Customer> existing = findByEmail(address);
        if (existing.isEmpty()) {
            try {
                create("Administrator", address, password, Role.ADMIN, false);
            } catch (DuplicateCustomerException e) {
                throw new IllegalStateException(e);
            }
            return;
        }
        Customer old = existing.get();
        if (old.getRole() == Role.ADMIN && !old.isDemo() && encoder.matches(password, old.getPasswordHash())) {
            return;
        }
        String hash = encoder.encode(password);
        store.write(tx -> {
            tx.save(new Customer(old.getName(), old.getId(), old.getEmail(), hash, Role.ADMIN, false,
                    old.getCreatedAt()));
            return null;
        });
    }

    public Optional<Customer> findByEmail(String email) {
        String address = normalizeEmail(email);
        return store.read(v -> v.customerByEmail(address));
    }

    public Optional<Customer> find(int id) {
        return store.read(v -> v.customer(id));
    }

    public List<Customer> all() {
        return store.read(v -> v.customers());
    }
}
