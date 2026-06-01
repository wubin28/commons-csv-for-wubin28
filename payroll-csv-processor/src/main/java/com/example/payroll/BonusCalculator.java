package com.example.payroll;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class BonusCalculator {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    public static BigDecimal calculate(final BigDecimal baseSalary, final BigDecimal bonusRate) {
        return baseSalary.multiply(bonusRate).divide(HUNDRED, 2, RoundingMode.HALF_UP);
    }
}
