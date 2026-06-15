package com.example.payroll;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CsvWriterTest {

    private final CsvWriter writer = new CsvWriter();

    @Test
    void testWritePayroll_headerAndOneRow(@TempDir Path tempDir) throws IOException {
        PayrollRecord record = new PayrollRecord(
                "E001", "Alice", "Engineering",
                new BigDecimal("10000.00"), new BigDecimal("2000.00"),
                new BigDecimal("12000.00"), new BigDecimal("490.00"),
                new BigDecimal("11510.00"));

        writer.write(List.of(record), tempDir, YearMonth.of(2024, 1));

        Path outputFile = tempDir.resolve("payroll_2024_01.csv");
        assertThat(outputFile).exists();
        List<String> lines = Files.readAllLines(outputFile);
        assertThat(lines).hasSizeGreaterThanOrEqualTo(2);
        assertThat(lines.get(0)).contains("employee_id", "name", "net_pay");
        assertThat(lines.get(1)).contains("E001", "Alice", "11510.00");
    }

    @Test
    void testWritePayroll_outputDirectoryCreatedIfAbsent(@TempDir Path tempDir) throws IOException {
        Path nestedDir = tempDir.resolve("output").resolve("nested");
        PayrollRecord record = new PayrollRecord(
                "E001", "Alice", "Engineering",
                new BigDecimal("10000.00"), new BigDecimal("2000.00"),
                new BigDecimal("12000.00"), new BigDecimal("490.00"),
                new BigDecimal("11510.00"));

        writer.write(List.of(record), nestedDir, YearMonth.of(2024, 1));

        assertThat(nestedDir.resolve("payroll_2024_01.csv")).exists();
    }
}
