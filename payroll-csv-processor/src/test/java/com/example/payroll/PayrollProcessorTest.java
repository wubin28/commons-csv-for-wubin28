package com.example.payroll;

import com.example.payroll.model.ProcessingSummary;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.Reader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PayrollProcessorTest {

    // ── Scenario 1 (HP-1): 标准端到端薪资批量处理 ──────────────────────────────
    @Test
    void processPayroll_withValidInputFiles_generatesPayrollAndSummaryFiles(
            @TempDir Path tempDir) throws Exception {

        String employeesCsv = "工号,姓名,部门,基本工资,入职日期\n"
                + "EMP-001,张三,技术部,10000.00,2020-01-01\n"
                + "EMP-002,李四,销售部,8000.00,2019-06-15\n";
        String bonusRulesCsv = "部门,绩效等级,奖金比例\n"
                + "技术部,A,20\n"
                + "销售部,B,10\n";
        String attendanceCsv = "工号,出勤天数,标准工作日\n"
                + "EMP-001,22,22\n"
                + "EMP-002,22,22\n";

        Path employeesPath = tempDir.resolve("employees.csv");
        Path bonusRulesPath = tempDir.resolve("bonus_rules.csv");
        Path attendancePath = tempDir.resolve("attendance.csv");
        Files.writeString(employeesPath, employeesCsv, StandardCharsets.UTF_8);
        Files.writeString(bonusRulesPath, bonusRulesCsv, StandardCharsets.UTF_8);
        Files.writeString(attendancePath, attendanceCsv, StandardCharsets.UTF_8);

        Path outputDir = tempDir.resolve("output");
        Files.createDirectories(outputDir);

        PayrollProcessor processor = new PayrollProcessor();
        ProcessingSummary summary = processor.process(
                employeesPath, bonusRulesPath, attendancePath, "2026-05", outputDir);

        // Output files exist
        Path payrollFile = outputDir.resolve("payroll_2026_05.csv");
        Path deptSummaryFile = outputDir.resolve("dept_summary.csv");
        assertTrue(Files.exists(payrollFile));
        assertTrue(Files.exists(deptSummaryFile));

        // payroll CSV contains both employees
        String payrollContent = Files.readString(payrollFile, StandardCharsets.UTF_8);
        assertTrue(payrollContent.contains("EMP-001"));
        assertTrue(payrollContent.contains("EMP-002"));

        // dept_summary CSV contains both departments
        String deptContent = Files.readString(deptSummaryFile, StandardCharsets.UTF_8);
        assertTrue(deptContent.contains("技术部"));
        assertTrue(deptContent.contains("销售部"));

        // ProcessingSummary counts
        assertEquals(2, summary.getProcessedCount());
        assertEquals(2, summary.getGeneratedCount());
        assertEquals(0, summary.getSkippedCount());

        // Exact salary amounts via BigDecimal
        Map<String, BigDecimal> salaries = parsePayrollSalaries(payrollFile);
        assertEquals(new BigDecimal("12000.00"), salaries.get("EMP-001"));
        assertEquals(new BigDecimal("8800.00"), salaries.get("EMP-002"));
    }

    // ── Scenario 2 (SP-1): 员工部门字段为空时防止 NullPointerException ─────────
    @Test
    void processPayroll_whenEmployeeDepartmentIsEmpty_skipsBonusWithWarning(
            @TempDir Path tempDir) throws Exception {

        String employeesCsv = "工号,姓名,部门,基本工资,入职日期\n"
                + "EMP-001,张三,,10000.00,2020-01-01\n";
        String bonusRulesCsv = "部门,绩效等级,奖金比例\n技术部,A,20\n";
        String attendanceCsv = "工号,出勤天数,标准工作日\nEMP-001,22,22\n";

        Path employeesPath = tempDir.resolve("employees.csv");
        Path bonusRulesPath = tempDir.resolve("bonus_rules.csv");
        Path attendancePath = tempDir.resolve("attendance.csv");
        Files.writeString(employeesPath, employeesCsv, StandardCharsets.UTF_8);
        Files.writeString(bonusRulesPath, bonusRulesCsv, StandardCharsets.UTF_8);
        Files.writeString(attendancePath, attendanceCsv, StandardCharsets.UTF_8);

        Path outputDir = tempDir.resolve("output");
        Files.createDirectories(outputDir);

        PayrollProcessor processor = new PayrollProcessor();

        ProcessingSummary summary = assertDoesNotThrow(() ->
                processor.process(employeesPath, bonusRulesPath, attendancePath, "2026-05", outputDir));

        assertEquals(1, summary.getSkippedBonusCount());
        assertTrue(summary.getWarnings().stream()
                .anyMatch(w -> w.contains("员工EMP-001部门字段为空，已跳过奖金计算，请核实数据")));

        // EMP-001 exists in payroll with bonus=0 and total=baseSalary
        Path payrollFile = outputDir.resolve("payroll_2026_05.csv");
        Map<String, BigDecimal> bonuses = parsePayrollBonuses(payrollFile);
        Map<String, BigDecimal> salaries = parsePayrollSalaries(payrollFile);

        assertEquals(new BigDecimal("0.00"), bonuses.get("EMP-001"));
        assertEquals(new BigDecimal("10000.00"), salaries.get("EMP-001"));
    }

    // ── Scenario 3 (SP-2): CSV 未配置表头却按列名访问 ──────────────────────────
    @Test
    void readCsv_whenHeaderNotConfigured_throwsConfigurationException() throws Exception {
        String csvContent = "工号,姓名,工资\nEMP-001,张三,10000";

        CsvConfigurationException exception = assertThrows(CsvConfigurationException.class, () ->
                CsvReader.readWithoutHeader(csvContent, "工资"));

        assertEquals(
                "CSV 格式配置错误：未启用表头映射，请在 CSVFormat 中调用 withHeader() 方法",
                exception.getMessage());
        assertInstanceOf(IllegalStateException.class, exception.getCause());
    }

    // ── Scenario 4 (SP-3): CSV 存在重复列名 ────────────────────────────────────
    @Test
    void readCsv_whenDuplicateHeaderExists_throwsDuplicateHeaderException() throws Exception {
        String csvContent = "工号,姓名,备注,备注\nEMP-001,张三,绩效备注,附加说明";

        DuplicateHeaderException exception = assertThrows(DuplicateHeaderException.class, () ->
                CsvReader.detectDuplicateHeaders(csvContent));

        assertEquals(
                "CSV 文件解析失败：存在重复列名 '备注'，请修正文件后重新上传",
                exception.getMessage());
    }

    // ── Scenario 5 (SP-4): BigDecimal 精度（大额薪资奖金）──────────────────────
    @Test
    void calculateBonus_withLargeSalaryAndFractionalRate_maintainsPrecision() {
        final BigDecimal baseSalary = new BigDecimal("99999.00");
        final BigDecimal bonusRate = new BigDecimal("15");

        final BigDecimal bonus = BonusCalculator.calculate(baseSalary, bonusRate);
        final BigDecimal totalSalary = baseSalary.add(bonus);

        assertEquals(new BigDecimal("14999.85"), bonus);
        assertEquals(new BigDecimal("114998.85"), totalSalary);
    }

    // ── Scenario 6 (SP-5): 出勤 CSV 中存在员工名单以外的工号 ───────────────────
    @Test
    void processPayroll_whenAttendanceHasUnknownEmployeeId_skipsWithWarning(
            @TempDir Path tempDir) throws Exception {

        String employeesCsv = "工号,姓名,部门,基本工资,入职日期\n"
                + "EMP-001,张三,技术部,10000.00,2020-01-01\n";
        String bonusRulesCsv = "部门,绩效等级,奖金比例\n技术部,A,20\n";
        String attendanceCsv = "工号,出勤天数,标准工作日\n"
                + "EMP-001,22,22\n"
                + "EMP-9999,20,22\n";

        Path employeesPath = tempDir.resolve("employees.csv");
        Path bonusRulesPath = tempDir.resolve("bonus_rules.csv");
        Path attendancePath = tempDir.resolve("attendance.csv");
        Files.writeString(employeesPath, employeesCsv, StandardCharsets.UTF_8);
        Files.writeString(bonusRulesPath, bonusRulesCsv, StandardCharsets.UTF_8);
        Files.writeString(attendancePath, attendanceCsv, StandardCharsets.UTF_8);

        Path outputDir = tempDir.resolve("output");
        Files.createDirectories(outputDir);

        PayrollProcessor processor = new PayrollProcessor();
        ProcessingSummary summary = processor.process(
                employeesPath, bonusRulesPath, attendancePath, "2026-05", outputDir);

        // EMP-9999 does not appear in payroll
        Path payrollFile = outputDir.resolve("payroll_2026_05.csv");
        String payrollContent = Files.readString(payrollFile, StandardCharsets.UTF_8);
        assertFalse(payrollContent.contains("EMP-9999"));

        // Warning logged
        assertTrue(summary.getWarnings().stream()
                .anyMatch(w -> w.contains("出勤记录中工号 EMP-9999 在员工名单中不存在，已忽略")));

        assertEquals(1, summary.getUnmatchedAttendanceCount());

        // EMP-001 is processed normally
        Map<String, BigDecimal> salaries = parsePayrollSalaries(payrollFile);
        assertEquals(new BigDecimal("12000.00"), salaries.get("EMP-001"));
    }

    // ── Scenario 7 (SP-6): 员工部门存在但无对应奖金规则 → 奖金为 0 ─────────────
    @Test
    void processPayroll_whenDepartmentHasNoBonusRule_bonusIsZero(
            @TempDir Path tempDir) throws Exception {

        String employeesCsv = "工号,姓名,部门,基本工资,入职日期\n"
                + "EMP-001,张三,财务部,10000.00,2020-01-01\n";
        String bonusRulesCsv = "部门,绩效等级,奖金比例\n技术部,A,20\n";
        String attendanceCsv = "工号,出勤天数,标准工作日\nEMP-001,22,22\n";

        Path employeesPath = tempDir.resolve("employees.csv");
        Path bonusRulesPath = tempDir.resolve("bonus_rules.csv");
        Path attendancePath = tempDir.resolve("attendance.csv");
        Files.writeString(employeesPath, employeesCsv, StandardCharsets.UTF_8);
        Files.writeString(bonusRulesPath, bonusRulesCsv, StandardCharsets.UTF_8);
        Files.writeString(attendancePath, attendanceCsv, StandardCharsets.UTF_8);

        Path outputDir = tempDir.resolve("output");
        Files.createDirectories(outputDir);

        PayrollProcessor processor = new PayrollProcessor();
        ProcessingSummary summary = processor.process(
                employeesPath, bonusRulesPath, attendancePath, "2026-05", outputDir);

        assertEquals(1, summary.getProcessedCount());
        Path payrollFile = outputDir.resolve("payroll_2026_05.csv");
        Map<String, BigDecimal> bonuses = parsePayrollBonuses(payrollFile);
        Map<String, BigDecimal> salaries = parsePayrollSalaries(payrollFile);
        assertEquals(new BigDecimal("0.00"), bonuses.get("EMP-001"));
        assertEquals(new BigDecimal("10000.00"), salaries.get("EMP-001"));
    }

    // ── Scenario 8 (SP-7): 同部门存在重复奖金规则 → 取第一条 ────────────────────
    @Test
    void processPayroll_whenDuplicateBonusRulesExist_usesFirstRule(
            @TempDir Path tempDir) throws Exception {

        String employeesCsv = "工号,姓名,部门,基本工资,入职日期\n"
                + "EMP-001,张三,技术部,10000.00,2020-01-01\n";
        String bonusRulesCsv = "部门,绩效等级,奖金比例\n"
                + "技术部,A,20\n"
                + "技术部,B,10\n";
        String attendanceCsv = "工号,出勤天数,标准工作日\nEMP-001,22,22\n";

        Path employeesPath = tempDir.resolve("employees.csv");
        Path bonusRulesPath = tempDir.resolve("bonus_rules.csv");
        Path attendancePath = tempDir.resolve("attendance.csv");
        Files.writeString(employeesPath, employeesCsv, StandardCharsets.UTF_8);
        Files.writeString(bonusRulesPath, bonusRulesCsv, StandardCharsets.UTF_8);
        Files.writeString(attendancePath, attendanceCsv, StandardCharsets.UTF_8);

        Path outputDir = tempDir.resolve("output");
        Files.createDirectories(outputDir);

        PayrollProcessor processor = new PayrollProcessor();
        processor.process(employeesPath, bonusRulesPath, attendancePath, "2026-05", outputDir);

        // First rule (rate=20) wins: 10000 * 20% = 2000.00
        Path payrollFile = outputDir.resolve("payroll_2026_05.csv");
        Map<String, BigDecimal> bonuses = parsePayrollBonuses(payrollFile);
        Map<String, BigDecimal> salaries = parsePayrollSalaries(payrollFile);
        assertEquals(new BigDecimal("2000.00"), bonuses.get("EMP-001"));
        assertEquals(new BigDecimal("12000.00"), salaries.get("EMP-001"));
    }

    // ── Helper: parse 应发工资 column from payroll CSV ─────────────────────────
    private Map<String, BigDecimal> parsePayrollSalaries(final Path payrollFile) throws Exception {
        return parsePayrollColumn(payrollFile, "应发工资");
    }

    private Map<String, BigDecimal> parsePayrollBonuses(final Path payrollFile) throws Exception {
        return parsePayrollColumn(payrollFile, "奖金");
    }

    private Map<String, BigDecimal> parsePayrollColumn(
            final Path payrollFile, final String columnName) throws Exception {
        final CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader("工号", "姓名", "部门", "基本工资", "奖金", "应发工资")
                .setSkipHeaderRecord(true)
                .get();
        final Map<String, BigDecimal> result = new HashMap<>();
        try (Reader reader = Files.newBufferedReader(payrollFile, StandardCharsets.UTF_8);
             CSVParser parser = CSVParser.parse(reader, format)) {
            for (final CSVRecord record : parser) {
                result.put(record.get("工号"), new BigDecimal(record.get(columnName)));
            }
        }
        return result;
    }
}
