package com.sportsfacility.service;

/**
 * One start hour of a day on the booking page.
 *
 * @param hour the hour
 * @param state its availability
 */
public record Slot(int hour, SlotState state) {
    /**
     * Tells whether the hour can be chosen.
     *
     * @return {@code true} if free
     */
    public boolean free() {
        return state == SlotState.FREE;
    }
}
