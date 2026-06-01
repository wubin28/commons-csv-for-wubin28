package com.example.payroll.model;

public class AttendanceRecord {

    private final String employeeId;
    private final int attendanceDays;
    private final int workingDays;

    public AttendanceRecord(final String employeeId, final int attendanceDays,
                            final int workingDays) {
        this.employeeId = employeeId;
        this.attendanceDays = attendanceDays;
        this.workingDays = workingDays;
    }

    public String getEmployeeId() { return employeeId; }
    public int getAttendanceDays() { return attendanceDays; }
    public int getWorkingDays() { return workingDays; }
}
