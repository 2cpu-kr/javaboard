package com.javaboard.service.common;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Rates shown on statistics screens. */
public final class Rates {

    private Rates() {
    }

    /** {@code part} per 100 of {@code whole} with two decimals ("0.00" when {@code whole} is 0), e.g. clicks per impressions. */
    public static String percent(long part, long whole) {
        if (whole == 0) {
            return "0.00";
        }
        return BigDecimal.valueOf(part * 100L).divide(BigDecimal.valueOf(whole), 2, RoundingMode.HALF_UP).toPlainString();
    }
}
