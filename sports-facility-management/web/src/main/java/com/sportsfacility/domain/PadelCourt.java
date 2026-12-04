package com.sportsfacility.domain;

import java.math.BigDecimal;

/** A padel court, either indoor or outdoor. */
public class PadelCourt extends Pitch {
    private final boolean indoor;

    /**
     * Creates a padel court.
     *
     * @param facilityID positive facility ID
     * @param hourlyRate positive price per hour
     * @param indoor whether the court is indoors
     * @throws NullPointerException if the rate is {@code null}
     * @throws IllegalArgumentException if the ID or rate is not positive
     */
    public PadelCourt(int facilityID, BigDecimal hourlyRate, boolean indoor) {
        super(facilityID, hourlyRate);
        this.indoor = indoor;
    }

    /**
     * Tells whether the court is indoors.
     *
     * @return {@code true} for an indoor court
     */
    public boolean isIndoor() {
        return indoor;
    }

    /**
     * Returns the sport.
     *
     * @return {@link Sport#PADEL}
     */
    @Override
    public Sport getSport() {
        return Sport.PADEL;
    }

    /**
     * Returns the kind code.
     *
     * @return {@code padel-indoor} or {@code padel-outdoor}
     */
    @Override
    public String getKind() {
        return indoor ? "padel-indoor" : "padel-outdoor";
    }

    /**
     * Copies the court with another hourly rate.
     *
     * @param rate the new rate
     * @return a new court with the same ID and location type
     * @throws IllegalArgumentException if the rate is not positive
     */
    @Override
    public Pitch withRate(BigDecimal rate) {
        return new PadelCourt(getFacilityID(), rate, indoor);
    }
}
