package com.sportsfacility.domain;

import java.math.BigDecimal;

/** Anything that has a fee. */
public interface Payable {
    /** Fee in Saudi riyals. */
    BigDecimal calculateFee();
}
