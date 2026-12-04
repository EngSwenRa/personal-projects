package com.sportsfacility.store;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import com.sportsfacility.domain.FootballPitch;
import com.sportsfacility.domain.PadelCourt;
import com.sportsfacility.domain.Pitch;
import com.sportsfacility.domain.Sport;

public record Catalog(List<Pitch> pitches, List<EquipmentOffer> equipment) {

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

    public Optional<Pitch> pitch(int id) {
        return pitches.stream().filter(p -> p.getFacilityID() == id).findFirst();
    }

    public List<EquipmentOffer> equipmentFor(Sport sport) {
        return equipment.stream().filter(e -> e.sport() == sport).toList();
    }
}
