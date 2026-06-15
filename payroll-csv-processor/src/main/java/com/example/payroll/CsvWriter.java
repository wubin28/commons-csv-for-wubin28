package com.example.payroll;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class CsvWriter {

    private static final String[] HEADERS = {
            "employee_id", "name", "department",
            "base_salary", "bonus", "gross_pay", "income_tax", "net_pay"
    };

    public void write(List<PayrollRecord> records, Path outputDir, YearMonth yearMonth) throws IOException {
        Files.createDirectories(outputDir);
        String fileName = "payroll_" + yearMonth.format(DateTimeFormatter.ofPattern("yyyy_MM")) + ".csv";
        Path outputFile = outputDir.resolve(fileName);

        try (Writer fileWriter = Files.newBufferedWriter(outputFile, StandardCharsets.UTF_8);
             CSVPrinter printer = CSVFormat.DEFAULT.print(fileWriter)) {
            printer.printRecord((Object[]) HEADERS);
            for (PayrollRecord r : records) {
                printer.printRecord(
                        r.getEmployeeId(),
                        r.getName(),
                        r.getDepartment(),
                        r.getBaseSalary().toPlainString(),
                        r.getBonus().toPlainString(),
                        r.getGrossPay().toPlainString(),
                        r.getIncomeTax().toPlainString(),
                        r.getNetPay().toPlainString()
                );
            }
        }
    }
}
