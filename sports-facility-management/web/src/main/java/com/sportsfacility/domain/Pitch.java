package com.sportsfacility.domain;

import java.math.BigDecimal;
import java.util.Objects;

/** A pitch rented by the hour. */
public abstract class Pitch extends SportsFacility {
    private final BigDecimal hourlyRate;

    protected Pitch(int facilityID, BigDecimal hourlyRate) {
        super(facilityID);
        Objects.requireNonNull(hourlyRate, "hourlyRate");
        if (hourlyRate.signum() <= 0) {
            throw new IllegalArgumentException("Hourly rate must be positive");
        }
        this.hourlyRate = hourlyRate;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public abstract Sport getSport();

    /** Stable code used for translated names. */
    public abstract String getKind();

    /** A copy with another rate, used to freeze the price of a reservation. */
    public abstract Pitch withRate(BigDecimal rate);

    @Override
    public String toString() {
        return "Facility ID: " + getFacilityID() + " | Hourly Rate: " + hourlyRate + " | Type: " + getKind();
    }
}
