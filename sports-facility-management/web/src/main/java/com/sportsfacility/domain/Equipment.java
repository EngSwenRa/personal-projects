package com.sportsfacility.domain;

import java.math.BigDecimal;
import java.util.Objects;

/** Rented equipment: a type, an hourly rate, the hours and the number of items. */
public class Equipment implements Payable {
    private final String type;
    private final BigDecimal hourlyRate;
    private final int rentHours;
    private final int quantity;

    public Equipment(String type, BigDecimal hourlyRate, int rentHours, int quantity) {
        this.type = Objects.requireNonNull(type, "type");
        this.hourlyRate = Objects.requireNonNull(hourlyRate, "hourlyRate");
        if (hourlyRate.signum() <= 0 || rentHours <= 0 || quantity <= 0) {
            throw new IllegalArgumentException("Rate, hours and quantity must be positive");
        }
        this.rentHours = rentHours;
        this.quantity = quantity;
    }

    public String getType() {
        return type;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public int getRentHours() {
        return rentHours;
    }

    public int getQuantity() {
        return quantity;
    }

    @Override
    public BigDecimal calculateFee() {
        return hourlyRate.multiply(BigDecimal.valueOf((long) rentHours * quantity));
    }
}
