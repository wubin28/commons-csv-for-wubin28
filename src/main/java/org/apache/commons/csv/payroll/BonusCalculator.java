package org.apache.commons.csv.payroll;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

/**
 * Calculates bonus based on department and performance level bonus rules.
 */
public class BonusCalculator {

    private final Map<String, BigDecimal> bonusRateMap;

    public BonusCalculator(Map<String, BigDecimal> bonusRateMap) {
        this.bonusRateMap = bonusRateMap;
    }

    public BigDecimal calculate(BigDecimal basicSalary, String department, String performanceLevel) {
        String key = department + "|" + performanceLevel;
        BigDecimal rate = bonusRateMap.getOrDefault(key, BigDecimal.ZERO);
        return basicSalary.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }
}
