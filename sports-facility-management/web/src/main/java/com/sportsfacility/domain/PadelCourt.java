package com.sportsfacility.domain;

import java.math.BigDecimal;

public class PadelCourt extends Pitch {
    private final boolean indoor;

    public PadelCourt(int facilityID, BigDecimal hourlyRate, boolean indoor) {
        super(facilityID, hourlyRate);
        this.indoor = indoor;
    }

    public boolean isIndoor() {
        return indoor;
    }

    @Override
    public Sport getSport() {
        return Sport.PADEL;
    }

    @Override
    public String getKind() {
        return indoor ? "padel-indoor" : "padel-outdoor";
    }

    @Override
    public Pitch withRate(BigDecimal rate) {
        return new PadelCourt(getFacilityID(), rate, indoor);
    }
}
