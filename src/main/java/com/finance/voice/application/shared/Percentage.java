package com.finance.voice.application.shared;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Cálculo de participação percentual usado em dashboards e relatórios.
 */
public final class Percentage {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private Percentage() {
    }

    public static BigDecimal of(BigDecimal value, BigDecimal total) {
        if (value == null || total == null || total.signum() == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return value.multiply(HUNDRED).divide(total, 2, RoundingMode.HALF_UP);
    }
}
