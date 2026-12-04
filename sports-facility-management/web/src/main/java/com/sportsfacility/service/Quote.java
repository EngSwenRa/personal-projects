package com.sportsfacility.service;

import java.math.BigDecimal;
import java.util.List;

import com.sportsfacility.domain.Equipment;
import com.sportsfacility.domain.Pitch;

public record Quote(Pitch pitch, int hours, List<Equipment> equipment, BigDecimal pitchFee, BigDecimal total) {
}
