package com.sportsfacility.domain;

import java.math.BigDecimal;

public class FootballPitch extends Pitch {
    private final int capacity;

    public FootballPitch(int facilityID, BigDecimal hourlyRate, int capacity) {
        super(facilityID, hourlyRate);
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive");
        }
        this.capacity = capacity;
    }

    public int getCapacity() {
        return capacity;
    }

    @Override
    public Sport getSport() {
        return Sport.FOOTBALL;
    }

    @Override
    public String getKind() {
        return "football";
    }

    @Override
    public Pitch withRate(BigDecimal rate) {
        return new FootballPitch(getFacilityID(), rate, capacity);
    }
}
