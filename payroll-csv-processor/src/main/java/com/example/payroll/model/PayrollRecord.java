package com.example.payroll.model;

import java.math.BigDecimal;

public class PayrollRecord {

    private final String employeeId;
    private final String name;
    private final String department;
    private final BigDecimal baseSalary;
    private final BigDecimal bonus;
    private final BigDecimal totalSalary;

    public PayrollRecord(final String employeeId, final String name, final String department,
                         final BigDecimal baseSalary, final BigDecimal bonus,
                         final BigDecimal totalSalary) {
        this.employeeId = employeeId;
        this.name = name;
        this.department = department;
        this.baseSalary = baseSalary;
        this.bonus = bonus;
        this.totalSalary = totalSalary;
    }

    public String getEmployeeId() { return employeeId; }
    public String getName() { return name; }
    public String getDepartment() { return department; }
    public BigDecimal getBaseSalary() { return baseSalary; }
    public BigDecimal getBonus() { return bonus; }
    public BigDecimal getTotalSalary() { return totalSalary; }
}
