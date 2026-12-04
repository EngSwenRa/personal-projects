package com.sportsfacility.store;

import java.math.BigDecimal;

import com.sportsfacility.domain.Sport;

/** Equipment that can be added to a booking of a given sport. */
public record EquipmentOffer(String code, Sport sport, BigDecimal hourlyRate) {
}
