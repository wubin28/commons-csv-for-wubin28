package com.example.payroll;

import java.math.BigDecimal;

public class Employee {
    private final String employeeId;
    private final String name;
    private final String department;
    private final BigDecimal baseSalary;
    private final String performanceGrade;
    private final String hireDate;

    public Employee(String employeeId, String name, String department,
                    BigDecimal baseSalary, String performanceGrade, String hireDate) {
        this.employeeId = employeeId;
        this.name = name;
        this.department = department;
        this.baseSalary = baseSalary;
        this.performanceGrade = performanceGrade;
        this.hireDate = hireDate;
    }

    public String getEmployeeId() { return employeeId; }
    public String getName() { return name; }
    public String getDepartment() { return department; }
    public BigDecimal getBaseSalary() { return baseSalary; }
    public String getPerformanceGrade() { return performanceGrade; }
    public String getHireDate() { return hireDate; }
}
