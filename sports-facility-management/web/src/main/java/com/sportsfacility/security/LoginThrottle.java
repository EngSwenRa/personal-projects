package com.sportsfacility.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.sportsfacility.domain.Customer;

/**
 * Limits failed logins: 5 per address and client, 30 per client, in 15 minutes. An attempt is counted before the
 * password is checked, so parallel requests cannot slip past the limit. Kept in memory only.
 */
@Component
public class LoginThrottle {
    static final int PER_ACCOUNT = 5;
    static final int PER_CLIENT = 30;
    static final Duration WINDOW = Duration.ofMinutes(15);
    private static final int MAX_ENTRIES = 10_000;

    /**
     * Attempts counted for one key.
     *
     * @param count number of counted attempts
     * @param since time of the first attempt of the current window
     */
    private record Bucket(int count, Instant since) {
    }

    private final Map<String, Bucket> buckets = new HashMap<>();
    private final Clock clock;

    /**
     * Creates an empty throttle.
     *
     * @param clock the clock used to time the windows
     */
    public LoginThrottle(Clock clock) {
        this.clock = clock;
    }

    /**
     * Registers a login attempt if both limits still allow one. A refused attempt is not counted. Spellings of an
     * address that name the same account share one counter.
     *
     * @param email the e-mail address being tried, as typed, may be {@code null}
     * @param client the address of the client
     * @return {@code true} if the attempt may proceed
     */
    public synchronized boolean tryAcquire(String email, String client) {
        Instant now = clock.instant();
        // Bound the memory use: drop expired entries first, and everything if the map is still full.
        if (buckets.size() >= MAX_ENTRIES) {
            buckets.values().removeIf(b -> expired(b, now));
            if (buckets.size() >= MAX_ENTRIES) {
                buckets.clear();
            }
        }
        // One counter per client and address pair, and one per client across all addresses.
        String account = accountKey(email, client);
        String host = "c:" + client;
        if (count(account, now) >= PER_ACCOUNT || count(host, now) >= PER_CLIENT) {
            return false;
        }
        increment(account, now);
        increment(host, now);
        return true;
    }

    /**
     * Undoes the counting for a successful login: forgets the counter of this address and client, and takes one
     * attempt off the client counter.
     *
     * @param email the e-mail address that signed in, as typed, may be {@code null}
     * @param client the address of the client
     */
    public synchronized void succeeded(String email, String client) {
        buckets.remove(accountKey(email, client));
        buckets.computeIfPresent("c:" + client, (k, b) -> new Bucket(Math.max(0, b.count() - 1), b.since()));
    }

    /** Forgets all counted attempts. */
    public synchronized void reset() {
        buckets.clear();
    }

    /**
     * Builds the key of the counter of one address and client, using the same comparison form of the address as the
     * account lookup.
     *
     * @param email the address as typed, may be {@code null}
     * @param client the address of the client
     * @return the bucket key
     */
    private static String accountKey(String email, String client) {
        return "a:" + client + "|" + Customer.emailKey(email);
    }

    /**
     * Tells whether the window of a bucket has ended.
     *
     * @param bucket the bucket
     * @param now the current time
     * @return {@code true} once the full window has passed since the bucket started
     */
    private static boolean expired(Bucket bucket, Instant now) {
        return !now.isBefore(bucket.since().plus(WINDOW));
    }

    /**
     * Returns the number of attempts in the current window.
     *
     * @param key the bucket key
     * @param now the current time
     * @return the count, or 0 if there is no bucket or it has expired
     */
    private int count(String key, Instant now) {
        Bucket bucket = buckets.get(key);
        return bucket == null || expired(bucket, now) ? 0 : bucket.count();
    }

    /**
     * Adds one attempt, starting a new window if the current count is zero. The window start is otherwise kept, so
     * later attempts do not extend it.
     *
     * @param key the bucket key
     * @param now the current time
     */
    private void increment(String key, Instant now) {
        int current = count(key, now);
        Instant since = current == 0 ? now : buckets.get(key).since();
        buckets.put(key, new Bucket(current + 1, since));
    }
}
