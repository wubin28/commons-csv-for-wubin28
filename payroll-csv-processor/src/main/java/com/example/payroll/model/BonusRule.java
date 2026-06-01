package com.example.payroll.model;

import java.math.BigDecimal;

public class BonusRule {

    private final String department;
    private final String performanceLevel;
    private final BigDecimal bonusRate;

    public BonusRule(final String department, final String performanceLevel,
                     final BigDecimal bonusRate) {
        this.department = department;
        this.performanceLevel = performanceLevel;
        this.bonusRate = bonusRate;
    }

    public String getDepartment() { return department; }
    public String getPerformanceLevel() { return performanceLevel; }
    public BigDecimal getBonusRate() { return bonusRate; }
}
