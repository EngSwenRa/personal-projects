package com.sportsfacility.service;

public record Slot(int hour, SlotState state) {
    public boolean free() {
        return state == SlotState.FREE;
    }
}
