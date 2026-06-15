package com.example.payroll;

import java.math.BigDecimal;

public class AttendanceRecord {
    private final String employeeId;
    private final BigDecimal daysWorked;
    private final BigDecimal daysOnLeave;

    public AttendanceRecord(String employeeId, BigDecimal daysWorked, BigDecimal daysOnLeave) {
        this.employeeId = employeeId;
        this.daysWorked = daysWorked;
        this.daysOnLeave = daysOnLeave;
    }

    public String getEmployeeId() { return employeeId; }
    public BigDecimal getDaysWorked() { return daysWorked; }
    public BigDecimal getDaysOnLeave() { return daysOnLeave; }
}
