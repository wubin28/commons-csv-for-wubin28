package com.example.payroll;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PayrollProcessorTest {

    private final PayrollProcessor processor = new PayrollProcessor();

    @Test
    void testFullPipeline_happyPath(@TempDir Path tempDir) throws IOException {
        Path employees = tempDir.resolve("employees.csv");
        Files.writeString(employees,
            "employee_id,name,department,base_salary,performance_grade,hire_date\n" +
            "E001,Alice,Engineering,10000.00,A,2020-01-01\n");

        Path bonusRules = tempDir.resolve("bonus_rules.csv");
        Files.writeString(bonusRules,
            "department,performance_grade,bonus_ratio\n" +
            "Engineering,A,0.20\n");

        Path attendance = tempDir.resolve("attendance.csv");
        Files.writeString(attendance,
            "employee_id,days_worked,days_on_leave\n" +
            "E001,22,0\n");

        Path outputDir = tempDir.resolve("output");

        ProcessingSummary summary = processor.process(employees, bonusRules, attendance, outputDir);

        assertThat(summary.getProcessedCount()).isEqualTo(1);
        assertThat(summary.getSkippedCount()).isEqualTo(0);
        assertThat(summary.getOutputPath()).isNotNull();

        Path outputFile = summary.getOutputPath();
        assertThat(outputFile).exists();
        List<String> lines = Files.readAllLines(outputFile);
        assertThat(lines.get(0)).contains("employee_id", "net_pay");
        // base=10000, bonus=2000, gross=12000, tax=490, net=11510
        assertThat(lines.get(1)).contains("E001", "Alice", "11510.00");
    }

    @Test
    void testMissingEmployeesFile(@TempDir Path tempDir) throws IOException {
        Path employees = tempDir.resolve("nonexistent_employees.csv");
        Path bonusRules = tempDir.resolve("bonus_rules.csv");
        Files.writeString(bonusRules, "department,performance_grade,bonus_ratio\n");
        Path attendance = tempDir.resolve("attendance.csv");
        Files.writeString(attendance, "employee_id,days_worked,days_on_leave\n");
        Path outputDir = tempDir.resolve("output");

        ProcessingSummary summary = processor.process(employees, bonusRules, attendance, outputDir);

        assertThat(summary.getProcessedCount()).isEqualTo(0);
        assertThat(outputDir).doesNotExist();
    }

    @Test
    void testMissingBonusRulesFile(@TempDir Path tempDir) throws IOException {
        Path employees = tempDir.resolve("employees.csv");
        Files.writeString(employees, "employee_id,name,department,base_salary,performance_grade,hire_date\n");
        Path bonusRules = tempDir.resolve("nonexistent_bonus_rules.csv");
        Path attendance = tempDir.resolve("attendance.csv");
        Files.writeString(attendance, "employee_id,days_worked,days_on_leave\n");
        Path outputDir = tempDir.resolve("output");

        ProcessingSummary summary = processor.process(employees, bonusRules, attendance, outputDir);

        assertThat(summary.getProcessedCount()).isEqualTo(0);
        assertThat(outputDir).doesNotExist();
    }

    @Test
    void testMissingAttendanceFile(@TempDir Path tempDir) throws IOException {
        Path employees = tempDir.resolve("employees.csv");
        Files.writeString(employees, "employee_id,name,department,base_salary,performance_grade,hire_date\n");
        Path bonusRules = tempDir.resolve("bonus_rules.csv");
        Files.writeString(bonusRules, "department,performance_grade,bonus_ratio\n");
        Path attendance = tempDir.resolve("nonexistent_attendance.csv");
        Path outputDir = tempDir.resolve("output");

        ProcessingSummary summary = processor.process(employees, bonusRules, attendance, outputDir);

        assertThat(summary.getProcessedCount()).isEqualTo(0);
        assertThat(outputDir).doesNotExist();
    }

    @Test
    void testSkippedRowsReflectedInSummary(@TempDir Path tempDir) throws IOException {
        Path employees = tempDir.resolve("employees.csv");
        Files.writeString(employees,
            "employee_id,name,department,base_salary,performance_grade,hire_date\n" +
            "E001,Alice,Engineering,10000.00,A,2020-01-01\n" +
            "E002,Bob,Engineering,abc,A,2021-01-01\n");

        Path bonusRules = tempDir.resolve("bonus_rules.csv");
        Files.writeString(bonusRules,
            "department,performance_grade,bonus_ratio\n" +
            "Engineering,A,0.20\n");

        Path attendance = tempDir.resolve("attendance.csv");
        Files.writeString(attendance,
            "employee_id,days_worked,days_on_leave\n" +
            "E001,22,0\n");

        Path outputDir = tempDir.resolve("output");
        ProcessingSummary summary = processor.process(employees, bonusRules, attendance, outputDir);

        assertThat(summary.getProcessedCount()).isEqualTo(1);
        assertThat(summary.getSkippedCount()).isEqualTo(1);
        Path outputFile = summary.getOutputPath();
        List<String> lines = Files.readAllLines(outputFile);
        assertThat(lines).hasSize(2); // header + 1 valid employee
    }
}
