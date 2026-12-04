package com.sportsfacility.domain;

/** Base type of every bookable facility. */
public abstract class SportsFacility {
    private final int facilityID;

    protected SportsFacility(int facilityID) {
        if (facilityID <= 0) {
            throw new IllegalArgumentException("Facility ID must be positive");
        }
        this.facilityID = facilityID;
    }

    public int getFacilityID() {
        return facilityID;
    }
}
