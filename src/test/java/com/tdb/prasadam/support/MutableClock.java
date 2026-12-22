package com.tdb.prasadam.support;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** A clock that stands still at an IST time chosen by the test. */
public class MutableClock extends Clock {

    public static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private volatile Instant now;

    public MutableClock(String istDateTime) {
        setIst(istDateTime);
    }

    public void setIst(String istDateTime) {
        now = LocalDateTime.parse(istDateTime).atZone(IST).toInstant();
    }

    @Override
    public Instant instant() {
        return now;
    }

    @Override
    public ZoneId getZone() {
        return IST;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return Clock.fixed(now, zone);
    }
}
