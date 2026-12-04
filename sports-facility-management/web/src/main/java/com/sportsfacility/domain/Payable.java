package com.sportsfacility.domain;

import java.math.BigDecimal;

/** Anything that has a fee. */
public interface Payable {
    /**
     * Computes the fee.
     *
     * @return the fee in Saudi riyals
     */
    BigDecimal calculateFee();
}
