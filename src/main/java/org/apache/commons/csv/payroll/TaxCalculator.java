package org.apache.commons.csv.payroll;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Calculates Chinese individual income tax (2018 reform, monthly, 5000 deduction).
 */
public class TaxCalculator {

    private static final BigDecimal BASIC_DEDUCTION = new BigDecimal("5000");

    private static final BigDecimal[][] BRACKETS = {
        {new BigDecimal("3000"),  new BigDecimal("0.03"),  BigDecimal.ZERO},
        {new BigDecimal("12000"), new BigDecimal("0.10"),  new BigDecimal("210")},
        {new BigDecimal("25000"), new BigDecimal("0.20"),  new BigDecimal("1410")},
        {new BigDecimal("35000"), new BigDecimal("0.25"),  new BigDecimal("2660")},
        {new BigDecimal("55000"), new BigDecimal("0.30"),  new BigDecimal("4410")},
        {new BigDecimal("80000"), new BigDecimal("0.35"),  new BigDecimal("7160")},
        {null,                    new BigDecimal("0.45"),  new BigDecimal("15160")},
    };

    public BigDecimal calculate(BigDecimal grossSalary) {
        BigDecimal taxable = grossSalary.subtract(BASIC_DEDUCTION);
        if (taxable.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        for (BigDecimal[] bracket : BRACKETS) {
            BigDecimal ceiling = bracket[0];
            BigDecimal rate = bracket[1];
            BigDecimal deduction = bracket[2];
            if (ceiling == null || taxable.compareTo(ceiling) <= 0) {
                BigDecimal tax = taxable.multiply(rate).subtract(deduction);
                return tax.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
            }
        }
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }
}
