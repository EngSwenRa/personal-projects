package com.sportsfacility.domain;

import java.math.BigDecimal;
import java.util.Objects;

/** Rented equipment: a type, an hourly rate, the hours and the number of items. */
public class Equipment implements Payable {
    private final String type;
    private final BigDecimal hourlyRate;
    private final int rentHours;
    private final int quantity;

    /**
     * Creates a rental line.
     *
     * @param type equipment code
     * @param hourlyRate price of one item for one hour
     * @param rentHours number of hours
     * @param quantity number of items
     * @throws NullPointerException if the type or rate is {@code null}
     * @throws IllegalArgumentException if the rate, hours or quantity is not positive
     */
    public Equipment(String type, BigDecimal hourlyRate, int rentHours, int quantity) {
        this.type = Objects.requireNonNull(type, "type");
        this.hourlyRate = Objects.requireNonNull(hourlyRate, "hourlyRate");
        if (hourlyRate.signum() <= 0 || rentHours <= 0 || quantity <= 0) {
            throw new IllegalArgumentException("Rate, hours and quantity must be positive");
        }
        this.rentHours = rentHours;
        this.quantity = quantity;
    }

    /**
     * Returns the equipment code.
     *
     * @return the code
     */
    public String getType() {
        return type;
    }

    /**
     * Returns the hourly rate of one item.
     *
     * @return the rate
     */
    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    /**
     * Returns the rented hours.
     *
     * @return the hours
     */
    public int getRentHours() {
        return rentHours;
    }

    /**
     * Returns the number of items.
     *
     * @return the quantity
     */
    public int getQuantity() {
        return quantity;
    }

    /**
     * Computes rate times hours times quantity.
     *
     * @return the fee in Saudi riyals
     */
    @Override
    public BigDecimal calculateFee() {
        return hourlyRate.multiply(BigDecimal.valueOf((long) rentHours * quantity));
    }
}
