package com.example.payroll.model;

import java.math.BigDecimal;

public class Employee {

    private final String employeeId;
    private final String name;
    private final String department;
    private final BigDecimal baseSalary;
    private final String joinDate;

    public Employee(final String employeeId, final String name, final String department,
                    final BigDecimal baseSalary, final String joinDate) {
        this.employeeId = employeeId;
        this.name = name;
        this.department = department;
        this.baseSalary = baseSalary;
        this.joinDate = joinDate;
    }

    public String getEmployeeId() { return employeeId; }
    public String getName() { return name; }
    public String getDepartment() { return department; }
    public BigDecimal getBaseSalary() { return baseSalary; }
    public String getJoinDate() { return joinDate; }
}
