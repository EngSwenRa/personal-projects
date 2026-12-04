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

/** Creates and looks up customer and administrator accounts. */
@Service
public class AccountService {
    private final DataStore store;
    private final PasswordEncoder encoder;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param store the data store
     * @param encoder the password encoder
     * @param clock the application clock
     */
    public AccountService(DataStore store, PasswordEncoder encoder, Clock clock) {
        this.store = store;
        this.encoder = encoder;
        this.clock = clock;
    }

    /**
     * Normalizes an address by trimming it and converting it to lower case.
     *
     * @param email the address, may be {@code null}
     * @return the normalized address, empty for {@code null}
     */
    public static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Registers a new customer account.
     *
     * @param name display name
     * @param email e-mail address
     * @param password plain password
     * @return the new customer
     * @throws DuplicateCustomerException if the address is already used
     * @throws IllegalArgumentException if the password does not meet the policy
     */
    public Customer register(String name, String email, String password) throws DuplicateCustomerException {
        return create(name, email, password, Role.CUSTOMER, false);
    }

    /**
     * Creates an account. The password is hashed before the store is locked; the duplicate check and the insert
     * happen in one transaction.
     *
     * @param name display name, trimmed before saving
     * @param email e-mail address, normalized before saving
     * @param password plain password
     * @param role role of the account
     * @param demo whether it is a demo account
     * @return the new account
     * @throws DuplicateCustomerException if the address is already used
     * @throws IllegalArgumentException if the password does not meet the policy
     */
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
     * Makes sure the configured administrator exists. The environment is authoritative: an existing account with
     * that address gets the administrator role and the configured password, and is no longer a demo account.
     *
     * @param email address of the administrator
     * @param password configured password
     * @throws IllegalStateException if the password does not meet the policy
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

    /**
     * Finds an account by e-mail address.
     *
     * @param email the address, normalized before the search
     * @return the account, or empty
     */
    public Optional<Customer> findByEmail(String email) {
        String address = normalizeEmail(email);
        return store.read(v -> v.customerByEmail(address));
    }

    /**
     * Finds an account by ID.
     *
     * @param id customer ID
     * @return the account, or empty
     */
    public Optional<Customer> find(int id) {
        return store.read(v -> v.customer(id));
    }

    /**
     * Returns all accounts, including administrators.
     *
     * @return the accounts
     */
    public List<Customer> all() {
        return store.read(v -> v.customers());
    }
}
