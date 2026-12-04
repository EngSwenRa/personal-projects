package com.sportsfacility.store;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import com.sportsfacility.domain.FootballPitch;
import com.sportsfacility.domain.PadelCourt;
import com.sportsfacility.domain.Pitch;
import com.sportsfacility.domain.Sport;

/**
 * The pitches and the equipment that can be rented.
 *
 * @param pitches the bookable pitches
 * @param equipment the equipment offers
 */
public record Catalog(List<Pitch> pitches, List<EquipmentOffer> equipment) {

    /**
     * Creates the initial catalog: one football pitch, an indoor and an outdoor padel court, and two equipment
     * offers per sport.
     *
     * @return the default catalog
     */
    public static Catalog seed() {
        return new Catalog(
                List.of(new FootballPitch(1, BigDecimal.valueOf(90), 12),
                        new PadelCourt(2, BigDecimal.valueOf(120), true),
                        new PadelCourt(3, BigDecimal.valueOf(100), false)),
                List.of(new EquipmentOffer("ball", Sport.FOOTBALL, BigDecimal.valueOf(10)),
                        new EquipmentOffer("bibs", Sport.FOOTBALL, BigDecimal.valueOf(5)),
                        new EquipmentOffer("racket", Sport.PADEL, BigDecimal.valueOf(20)),
                        new EquipmentOffer("padel-balls", Sport.PADEL, BigDecimal.valueOf(5))));
    }

    /**
     * Finds a pitch by ID.
     *
     * @param id facility ID
     * @return the pitch, or empty if unknown
     */
    public Optional<Pitch> pitch(int id) {
        return pitches.stream().filter(p -> p.getFacilityID() == id).findFirst();
    }

    /**
     * Lists the equipment offered for a sport.
     *
     * @param sport the sport
     * @return the offers in catalog order
     */
    public List<EquipmentOffer> equipmentFor(Sport sport) {
        return equipment.stream().filter(e -> e.sport() == sport).toList();
    }
}
