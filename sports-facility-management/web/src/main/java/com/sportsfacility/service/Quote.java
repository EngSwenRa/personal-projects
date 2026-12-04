package com.sportsfacility.service;

import java.math.BigDecimal;
import java.util.List;

import com.sportsfacility.domain.Equipment;
import com.sportsfacility.domain.Pitch;

/**
 * Price of a selection.
 *
 * @param pitch the pitch
 * @param hours duration in hours
 * @param equipment rented equipment
 * @param pitchFee fee of the pitch alone
 * @param total pitch fee plus equipment fees
 */
public record Quote(Pitch pitch, int hours, List<Equipment> equipment, BigDecimal pitchFee, BigDecimal total) {
}
