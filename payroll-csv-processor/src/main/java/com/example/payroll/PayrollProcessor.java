package com.example.payroll;

import com.example.payroll.model.AttendanceRecord;
import com.example.payroll.model.BonusRule;
import com.example.payroll.model.Employee;
import com.example.payroll.model.PayrollRecord;
import com.example.payroll.model.ProcessingSummary;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

public class PayrollProcessor {

    private static final Logger LOGGER = Logger.getLogger(PayrollProcessor.class.getName());

    public ProcessingSummary process(final Path employeesPath, final Path bonusRulesPath,
                                     final Path attendancePath, final String month,
                                     final Path outputDir) throws IOException {
        final ProcessingSummary summary = new ProcessingSummary();

        final List<Employee> employees = readEmployees(employeesPath);
        final List<BonusRule> bonusRules = readBonusRules(bonusRulesPath);
        final List<AttendanceRecord> attendanceRecords = readAttendance(attendancePath);

        // Build employee-id set for attendance validation
        final Set<String> employeeIdSet = new HashSet<>();
        for (final Employee e : employees) {
            employeeIdSet.add(e.getEmployeeId());
        }

        // Detect attendance records whose employee ID is not in the employee list (Scenario 6)
        for (final AttendanceRecord ar : attendanceRecords) {
            if (!employeeIdSet.contains(ar.getEmployeeId())) {
                final String warning = "出勤记录中工号 " + ar.getEmployeeId()
                        + " 在员工名单中不存在，已忽略";
                LOGGER.warning(warning);
                summary.addWarning(warning);
                summary.incrementUnmatchedAttendanceCount();
            }
        }

        // Build department -> bonus-rule map (first rule wins per department)
        final Map<String, BonusRule> bonusRuleMap = new HashMap<>();
        for (final BonusRule rule : bonusRules) {
            bonusRuleMap.putIfAbsent(rule.getDepartment(), rule);
        }

        // Process each employee
        final List<PayrollRecord> payrollRecords = new ArrayList<>();
        for (final Employee employee : employees) {
            summary.incrementProcessedCount();

            final BigDecimal bonus;
            final String dept = employee.getDepartment();

            if (dept == null || dept.isEmpty()) {
                // Scenario 2: empty department – skip bonus, record warning
                final String warning = "员工" + employee.getEmployeeId()
                        + "部门字段为空，已跳过奖金计算，请核实数据";
                LOGGER.warning(warning);
                summary.addWarning(warning);
                summary.incrementSkippedBonusCount();
                bonus = BigDecimal.ZERO;
            } else {
                final BonusRule rule = bonusRuleMap.get(dept);
                bonus = rule != null
                        ? BonusCalculator.calculate(employee.getBaseSalary(), rule.getBonusRate())
                        : BigDecimal.ZERO;
            }

            final BigDecimal totalSalary = employee.getBaseSalary().add(bonus);
            payrollRecords.add(new PayrollRecord(
                    employee.getEmployeeId(), employee.getName(), employee.getDepartment(),
                    employee.getBaseSalary(), bonus, totalSalary));
        }

        // Write payroll_YYYY_MM.csv
        final String payrollFileName = "payroll_" + month.replace("-", "_") + ".csv";
        writePayrollCsv(outputDir.resolve(payrollFileName), payrollRecords);

        // Write dept_summary.csv
        writeDeptSummaryCsv(outputDir.resolve("dept_summary.csv"), payrollRecords);

        summary.setGeneratedCount(payrollRecords.size());
        return summary;
    }

    // ── CSV readers ───────────────────────────────────────────────────────────

    private List<Employee> readEmployees(final Path path) throws IOException {
        final List<Employee> employees = new ArrayList<>();
        final CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader("工号", "姓名", "部门", "基本工资", "入职日期")
                .setSkipHeaderRecord(true)
                .get();
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8);
             CSVParser parser = CSVParser.parse(reader, format)) {
            for (final CSVRecord record : parser) {
                employees.add(new Employee(
                        record.get("工号"),
                        record.get("姓名"),
                        record.get("部门"),
                        new BigDecimal(record.get("基本工资")),
                        record.get("入职日期")));
            }
        }
        return employees;
    }

    private List<BonusRule> readBonusRules(final Path path) throws IOException {
        final List<BonusRule> rules = new ArrayList<>();
        final CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader("部门", "绩效等级", "奖金比例")
                .setSkipHeaderRecord(true)
                .get();
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8);
             CSVParser parser = CSVParser.parse(reader, format)) {
            for (final CSVRecord record : parser) {
                rules.add(new BonusRule(
                        record.get("部门"),
                        record.get("绩效等级"),
                        new BigDecimal(record.get("奖金比例"))));
            }
        }
        return rules;
    }

    private List<AttendanceRecord> readAttendance(final Path path) throws IOException {
        final List<AttendanceRecord> records = new ArrayList<>();
        final CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader("工号", "出勤天数", "标准工作日")
                .setSkipHeaderRecord(true)
                .get();
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8);
             CSVParser parser = CSVParser.parse(reader, format)) {
            for (final CSVRecord record : parser) {
                records.add(new AttendanceRecord(
                        record.get("工号"),
                        Integer.parseInt(record.get("出勤天数")),
                        Integer.parseInt(record.get("标准工作日"))));
            }
        }
        return records;
    }

    // ── CSV writers ───────────────────────────────────────────────────────────

    private void writePayrollCsv(final Path path,
                                  final List<PayrollRecord> records) throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader("工号", "姓名", "部门", "基本工资", "奖金", "应发工资")
                .get();
        try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8);
             CSVPrinter printer = new CSVPrinter(writer, format)) {
            for (final PayrollRecord r : records) {
                printer.printRecord(
                        r.getEmployeeId(),
                        r.getName(),
                        r.getDepartment(),
                        r.getBaseSalary().setScale(2, RoundingMode.HALF_UP),
                        r.getBonus().setScale(2, RoundingMode.HALF_UP),
                        r.getTotalSalary().setScale(2, RoundingMode.HALF_UP));
            }
        }
    }

    private void writeDeptSummaryCsv(final Path path,
                                      final List<PayrollRecord> records) throws IOException {
        // Aggregate by department
        final Map<String, BigDecimal[]> deptTotals = new HashMap<>();
        final Map<String, Integer> deptCounts = new HashMap<>();
        for (final PayrollRecord r : records) {
            final String dept = r.getDepartment() != null ? r.getDepartment() : "";
            deptTotals.computeIfAbsent(dept, k -> new BigDecimal[]{
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO});
            deptTotals.get(dept)[0] = deptTotals.get(dept)[0].add(r.getBaseSalary());
            deptTotals.get(dept)[1] = deptTotals.get(dept)[1].add(r.getBonus());
            deptTotals.get(dept)[2] = deptTotals.get(dept)[2].add(r.getTotalSalary());
            deptCounts.merge(dept, 1, Integer::sum);
        }

        final CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader("部门", "员工数", "基本工资总计", "奖金总计", "应发工资总计")
                .get();
        try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8);
             CSVPrinter printer = new CSVPrinter(writer, format)) {
            for (final Map.Entry<String, BigDecimal[]> entry : deptTotals.entrySet()) {
                final BigDecimal[] totals = entry.getValue();
                printer.printRecord(
                        entry.getKey(),
                        deptCounts.get(entry.getKey()),
                        totals[0].setScale(2, RoundingMode.HALF_UP),
                        totals[1].setScale(2, RoundingMode.HALF_UP),
                        totals[2].setScale(2, RoundingMode.HALF_UP));
            }
        }
    }
}
