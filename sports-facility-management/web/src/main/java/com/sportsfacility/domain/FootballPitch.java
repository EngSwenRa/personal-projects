package com.sportsfacility.domain;

import java.math.BigDecimal;

/** A football pitch with a player capacity. */
public class FootballPitch extends Pitch {
    private final int capacity;

    /**
     * Creates a football pitch.
     *
     * @param facilityID positive facility ID
     * @param hourlyRate positive price per hour
     * @param capacity positive number of players
     * @throws NullPointerException if the rate is {@code null}
     * @throws IllegalArgumentException if the ID, rate or capacity is not positive
     */
    public FootballPitch(int facilityID, BigDecimal hourlyRate, int capacity) {
        super(facilityID, hourlyRate);
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive");
        }
        this.capacity = capacity;
    }

    /**
     * Returns the player capacity.
     *
     * @return the number of players
     */
    public int getCapacity() {
        return capacity;
    }

    /**
     * Returns the sport.
     *
     * @return {@link Sport#FOOTBALL}
     */
    @Override
    public Sport getSport() {
        return Sport.FOOTBALL;
    }

    /**
     * Returns the kind code.
     *
     * @return {@code football}
     */
    @Override
    public String getKind() {
        return "football";
    }

    /**
     * Copies the pitch with another hourly rate.
     *
     * @param rate the new rate
     * @return a new football pitch with the same ID and capacity
     * @throws IllegalArgumentException if the rate is not positive
     */
    @Override
    public Pitch withRate(BigDecimal rate) {
        return new FootballPitch(getFacilityID(), rate, capacity);
    }
}
