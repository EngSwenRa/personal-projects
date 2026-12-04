package com.sportsfacility;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** A clock the tests move by hand, in Riyadh time. */
final class MutableClock extends Clock {
    static final ZoneId RIYADH = ZoneId.of("Asia/Riyadh");
    private volatile Instant now;

    MutableClock(String riyadhTime) {
        set(riyadhTime);
    }

    void set(String riyadhTime) {
        now = LocalDateTime.parse(riyadhTime).atZone(RIYADH).toInstant();
    }

    void advance(Duration duration) {
        now = now.plus(duration);
    }

    @Override
    public ZoneId getZone() {
        return RIYADH;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return Clock.fixed(now, zone == null ? ZoneOffset.UTC : zone);
    }

    @Override
    public Instant instant() {
        return now;
    }
}
