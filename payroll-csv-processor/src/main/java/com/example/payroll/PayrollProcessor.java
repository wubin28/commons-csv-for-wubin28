package com.example.payroll;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class PayrollProcessor {

    public static void main(String[] args) {
        System.out.println("not implemented");
    }

    public ProcessingSummary process(Path employeesPath, Path bonusRulesPath,
                                     Path attendancePath, Path outputDir) {
        ProcessingSummary summary = new ProcessingSummary();

        List<Path> missing = new ArrayList<>();
        if (!Files.exists(employeesPath)) missing.add(employeesPath);
        if (!Files.exists(bonusRulesPath)) missing.add(bonusRulesPath);
        if (!Files.exists(attendancePath)) missing.add(attendancePath);

        if (!missing.isEmpty()) {
            System.err.println("ERROR: Missing input file(s): " + missing);
            return summary;
        }

        CsvReader reader = new CsvReader();
        SalaryCalculator calc = new SalaryCalculator();
        CsvWriter writer = new CsvWriter();

        try {
            Map<String, BigDecimal> bonusRules = reader.readBonusRules(bonusRulesPath);
            Map<String, AttendanceRecord> attendance = reader.readAttendance(attendancePath);
            List<Employee> employees = reader.readEmployees(employeesPath, summary);

            List<PayrollRecord> records = new ArrayList<>();
            for (Employee emp : employees) {
                BigDecimal bonus = calc.calculateBonus(
                        emp.getBaseSalary(), emp.getDepartment(), emp.getPerformanceGrade(), bonusRules);
                BigDecimal grossPay = calc.calculateGrossPay(emp.getBaseSalary(), bonus);
                BigDecimal tax = calc.calculateIncomeTax(grossPay);
                BigDecimal netPay = calc.calculateNetPay(grossPay, tax);
                records.add(new PayrollRecord(
                        emp.getEmployeeId(), emp.getName(), emp.getDepartment(),
                        emp.getBaseSalary(), bonus, grossPay, tax, netPay));
                summary.incrementProcessed();
            }

            YearMonth yearMonth = YearMonth.now();
            writer.write(records, outputDir, yearMonth);

            String fileName = "payroll_" + yearMonth.format(java.time.format.DateTimeFormatter.ofPattern("yyyy_MM")) + ".csv";
            summary.setOutputPath(outputDir.resolve(fileName));

            printSummary(summary);

        } catch (MissingColumnException e) {
            System.err.println("ERROR: " + e.getMessage());
        } catch (IOException e) {
            System.err.println("ERROR reading/writing files: " + e.getMessage());
        }

        return summary;
    }

    private void printSummary(ProcessingSummary summary) {
        System.out.println("=== Payroll Processing Summary ===");
        System.out.println("Processed: " + summary.getProcessedCount());
        System.out.println("Skipped:   " + summary.getSkippedCount());
        if (!summary.getWarnings().isEmpty()) {
            System.out.println("Warnings:");
            summary.getWarnings().forEach(w -> System.out.println("  - " + w));
        }
        System.out.println("Output:    " + summary.getOutputPath());
    }
}
