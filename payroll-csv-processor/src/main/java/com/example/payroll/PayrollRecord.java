package com.example.payroll;

import java.math.BigDecimal;

public class PayrollRecord {
    private final String employeeId;
    private final String name;
    private final String department;
    private final BigDecimal baseSalary;
    private final BigDecimal bonus;
    private final BigDecimal grossPay;
    private final BigDecimal incomeTax;
    private final BigDecimal netPay;

    public PayrollRecord(String employeeId, String name, String department,
                         BigDecimal baseSalary, BigDecimal bonus, BigDecimal grossPay,
                         BigDecimal incomeTax, BigDecimal netPay) {
        this.employeeId = employeeId;
        this.name = name;
        this.department = department;
        this.baseSalary = baseSalary;
        this.bonus = bonus;
        this.grossPay = grossPay;
        this.incomeTax = incomeTax;
        this.netPay = netPay;
    }

    public String getEmployeeId() { return employeeId; }
    public String getName() { return name; }
    public String getDepartment() { return department; }
    public BigDecimal getBaseSalary() { return baseSalary; }
    public BigDecimal getBonus() { return bonus; }
    public BigDecimal getGrossPay() { return grossPay; }
    public BigDecimal getIncomeTax() { return incomeTax; }
    public BigDecimal getNetPay() { return netPay; }
}
