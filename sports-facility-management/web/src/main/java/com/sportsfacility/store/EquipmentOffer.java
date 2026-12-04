package com.sportsfacility.store;

import java.math.BigDecimal;

import com.sportsfacility.domain.Sport;

/**
 * Equipment that can be added to a booking of a given sport.
 *
 * @param code equipment code
 * @param sport the sport it belongs to
 * @param hourlyRate price of one item for one hour
 */
public record EquipmentOffer(String code, Sport sport, BigDecimal hourlyRate) {
}
