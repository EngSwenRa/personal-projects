package com.sportsfacility.domain;

import java.math.BigDecimal;
import java.util.Objects;

/** A pitch rented by the hour. */
public abstract class Pitch extends SportsFacility {
    private final BigDecimal hourlyRate;

    /**
     * Initializes the common data of a pitch.
     *
     * @param facilityID positive facility ID
     * @param hourlyRate positive price per hour
     * @throws NullPointerException if the rate is {@code null}
     * @throws IllegalArgumentException if the ID or rate is not positive
     */
    protected Pitch(int facilityID, BigDecimal hourlyRate) {
        super(facilityID);
        Objects.requireNonNull(hourlyRate, "hourlyRate");
        if (hourlyRate.signum() <= 0) {
            throw new IllegalArgumentException("Hourly rate must be positive");
        }
        this.hourlyRate = hourlyRate;
    }

    /**
     * Returns the price per hour.
     *
     * @return the hourly rate
     */
    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    /**
     * Returns the sport played on this pitch.
     *
     * @return the sport
     */
    public abstract Sport getSport();

    /**
     * Returns the stable code used for translated names.
     *
     * @return the kind code
     */
    public abstract String getKind();

    /**
     * Copies the pitch with another rate, used to freeze the price of a reservation.
     *
     * @param rate the new hourly rate
     * @return the copy
     */
    public abstract Pitch withRate(BigDecimal rate);

    /**
     * Describes the pitch with its ID, rate and kind.
     *
     * @return the description
     */
    @Override
    public String toString() {
        return "Facility ID: " + getFacilityID() + " | Hourly Rate: " + hourlyRate + " | Type: " + getKind();
    }
}
