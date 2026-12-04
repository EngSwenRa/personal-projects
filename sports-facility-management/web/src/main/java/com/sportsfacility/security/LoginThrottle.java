package com.sportsfacility.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

/**
 * Limits failed logins: 5 per address and client, 30 per client, in 15 minutes. An attempt is counted before
 * the password is checked, so parallel requests cannot slip past the limit. Kept in memory only.
 */
@Component
public class LoginThrottle {
    static final int PER_ACCOUNT = 5;
    static final int PER_CLIENT = 30;
    static final Duration WINDOW = Duration.ofMinutes(15);
    private static final int MAX_ENTRIES = 10_000;

    private record Bucket(int count, Instant since) {
    }

    private final Map<String, Bucket> buckets = new HashMap<>();
    private final Clock clock;

    public LoginThrottle(Clock clock) {
        this.clock = clock;
    }

    public synchronized boolean tryAcquire(String email, String client) {
        Instant now = clock.instant();
        if (buckets.size() >= MAX_ENTRIES) {
            buckets.values().removeIf(b -> expired(b, now));
            if (buckets.size() >= MAX_ENTRIES) {
                buckets.clear();
            }
        }
        String account = "a:" + client + "|" + email;
        String host = "c:" + client;
        if (count(account, now) >= PER_ACCOUNT || count(host, now) >= PER_CLIENT) {
            return false;
        }
        increment(account, now);
        increment(host, now);
        return true;
    }

    public synchronized void succeeded(String email, String client) {
        buckets.remove("a:" + client + "|" + email);
        buckets.computeIfPresent("c:" + client, (k, b) -> new Bucket(Math.max(0, b.count() - 1), b.since()));
    }

    public synchronized void reset() {
        buckets.clear();
    }

    private static boolean expired(Bucket bucket, Instant now) {
        return !now.isBefore(bucket.since().plus(WINDOW));
    }

    private int count(String key, Instant now) {
        Bucket bucket = buckets.get(key);
        return bucket == null || expired(bucket, now) ? 0 : bucket.count();
    }

    private void increment(String key, Instant now) {
        int current = count(key, now);
        Instant since = current == 0 ? now : buckets.get(key).since();
        buckets.put(key, new Bucket(current + 1, since));
    }
}
