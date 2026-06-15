package com.example.payroll;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CsvReaderTest {

    private final CsvReader reader = new CsvReader();

    @Test
    void testReadEmployees_missingBaseSalaryColumn(@TempDir Path tempDir) throws IOException {
        Path csv = tempDir.resolve("employees.csv");
        Files.writeString(csv,
            "employee_id,name,department,hire_date\n" +
            "E001,Alice,Engineering,2020-01-01\n");

        assertThatThrownBy(() -> reader.readEmployees(csv))
                .isInstanceOf(MissingColumnException.class)
                .hasMessageContaining("employees.csv")
                .hasMessageContaining("base_salary");
    }

    @Test
    void testReadBonusRules_missingBonusRatioColumn(@TempDir Path tempDir) throws IOException {
        Path csv = tempDir.resolve("bonus_rules.csv");
        Files.writeString(csv,
            "department,performance_grade\n" +
            "Engineering,A\n");

        assertThatThrownBy(() -> reader.readBonusRules(csv))
                .isInstanceOf(MissingColumnException.class)
                .hasMessageContaining("bonus_rules.csv")
                .hasMessageContaining("bonus_ratio");
    }

    @Test
    void testReadAttendance_missingDaysWorkedColumn(@TempDir Path tempDir) throws IOException {
        Path csv = tempDir.resolve("attendance.csv");
        Files.writeString(csv,
            "employee_id,days_on_leave\n" +
            "E001,0\n");

        assertThatThrownBy(() -> reader.readAttendance(csv))
                .isInstanceOf(MissingColumnException.class)
                .hasMessageContaining("attendance.csv")
                .hasMessageContaining("days_worked");
    }

    @Test
    void testReadEmployees_nonNumericBaseSalary(@TempDir Path tempDir) throws IOException {
        Path csv = tempDir.resolve("employees.csv");
        Files.writeString(csv,
            "employee_id,name,department,base_salary,performance_grade,hire_date\n" +
            "E001,Alice,Engineering,abc,A,2020-01-01\n" +
            "E002,Bob,Engineering,8000.00,B,2021-01-01\n");

        ProcessingSummary summary = new ProcessingSummary();
        List<Employee> employees = reader.readEmployees(csv, summary);

        assertThat(employees).hasSize(1);
        assertThat(employees.get(0).getEmployeeId()).isEqualTo("E002");
        assertThat(summary.getSkippedCount()).isEqualTo(1);
    }

    @Test
    void testReadAttendance_validFile(@TempDir Path tempDir) throws IOException {
        Path csv = tempDir.resolve("attendance.csv");
        Files.writeString(csv,
            "employee_id,days_worked,days_on_leave\n" +
            "E001,22,0\n" +
            "E002,20,2\n");

        Map<String, AttendanceRecord> attendance = reader.readAttendance(csv);

        assertThat(attendance).containsKey("E001");
        assertThat(attendance.get("E001").getDaysWorked()).isEqualByComparingTo(new BigDecimal("22"));
        assertThat(attendance.get("E002").getDaysOnLeave()).isEqualByComparingTo(new BigDecimal("2"));
    }

    @Test
    void testReadBonusRules_validFile(@TempDir Path tempDir) throws IOException {
        Path csv = tempDir.resolve("bonus_rules.csv");
        Files.writeString(csv,
            "department,performance_grade,bonus_ratio\n" +
            "Engineering,A,0.20\n" +
            "Sales,B,0.10\n");

        Map<String, BigDecimal> rules = reader.readBonusRules(csv);

        assertThat(rules).containsKey("Engineering|A");
        assertThat(rules.get("Engineering|A")).isEqualByComparingTo(new BigDecimal("0.20"));
        assertThat(rules).containsKey("Sales|B");
    }

    @Test
    void testReadEmployees_validFile(@TempDir Path tempDir) throws IOException {
        Path csv = tempDir.resolve("employees.csv");
        Files.writeString(csv,
            "employee_id,name,department,base_salary,performance_grade,hire_date\n" +
            "E001,Alice,Engineering,10000.00,A,2020-01-01\n" +
            "E002,Bob,Sales,8000.00,B,2019-06-15\n");

        List<Employee> employees = reader.readEmployees(csv);

        assertThat(employees).hasSize(2);
        Employee alice = employees.get(0);
        assertThat(alice.getEmployeeId()).isEqualTo("E001");
        assertThat(alice.getName()).isEqualTo("Alice");
        assertThat(alice.getDepartment()).isEqualTo("Engineering");
        assertThat(alice.getBaseSalary()).isEqualByComparingTo(new BigDecimal("10000.00"));
    }
}
