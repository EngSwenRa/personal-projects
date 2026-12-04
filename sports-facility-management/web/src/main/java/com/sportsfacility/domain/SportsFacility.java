package com.sportsfacility.domain;

/** Base type of every bookable facility. */
public abstract class SportsFacility {
    private final int facilityID;

    /**
     * Initializes the facility ID.
     *
     * @param facilityID positive ID
     * @throws IllegalArgumentException if the ID is not positive
     */
    protected SportsFacility(int facilityID) {
        if (facilityID <= 0) {
            throw new IllegalArgumentException("Facility ID must be positive");
        }
        this.facilityID = facilityID;
    }

    /**
     * Returns the facility ID.
     *
     * @return the ID
     */
    public int getFacilityID() {
        return facilityID;
    }
}
