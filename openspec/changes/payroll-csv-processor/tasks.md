## 1. Project Skeleton

- [ ] 1.1 Create directory `payroll-csv-processor/` with Maven standard layout: `src/main/java/com/example/payroll/`, `src/test/java/com/example/payroll/`, `src/main/resources/`, `src/test/resources/`
- [ ] 1.2 Create `payroll-csv-processor/pom.xml` with: Java 11 source/target, dependencies on `commons-csv 1.14.1-SNAPSHOT`, JUnit 5, AssertJ, SLF4J API, Logback Classic; configure `maven-jar-plugin` for executable fat-jar with `Main-Class: com.example.payroll.PayrollProcessor`
- [ ] 1.3 Create stub classes: `PayrollProcessor` (main method, prints "not implemented"), `CsvReader`, `SalaryCalculator`, `CsvWriter`, `PayrollRecord` (plain POJO), `ProcessingSummary` (counters + output paths)
- [ ] 1.4 Verify `mvn test` compiles and passes (zero tests is fine at this point)

## 2. Happy Path — CSV Input Reading (AC-HP-01 / EARS-IN-01..03)

- [ ] 2.1 RED: Write `CsvReaderTest#testReadEmployees_validFile` using `@TempDir` — write a minimal `employees.csv` fixture, call `CsvReader.readEmployees(path)`, assert list size and a field value; test fails because `readEmployees` is not implemented
- [ ] 2.2 GREEN: Implement `CsvReader.readEmployees(Path)` using `CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build()` to parse the file and map each record to an `Employee` domain object; test passes
- [ ] 2.3 REFACTOR: Extract column-name constants into a `ColumnNames` inner class; ensure `CsvReader` is stateless (all methods static or via constructor taking no mutable state)

- [ ] 2.4 RED: Write `CsvReaderTest#testReadBonusRules_validFile` — fixture `bonus_rules.csv`, call `CsvReader.readBonusRules(path)`, assert map entry; test fails
- [ ] 2.5 GREEN: Implement `CsvReader.readBonusRules(Path)` returning `Map<String, BigDecimal>` keyed by `"department|performance_grade"`; test passes
- [ ] 2.6 REFACTOR: Unify fixture-writing helper into a shared `CsvTestHelper` utility used by all CSV reader tests

- [ ] 2.7 RED: Write `CsvReaderTest#testReadAttendance_validFile` — fixture `attendance.csv`, call `CsvReader.readAttendance(path)`, assert map entry; test fails
- [ ] 2.8 GREEN: Implement `CsvReader.readAttendance(Path)` returning `Map<String, AttendanceRecord>`; test passes
- [ ] 2.9 REFACTOR: Review three read methods for duplicated CSV-open/parse boilerplate; extract shared `openParser(Path, CSVFormat)` helper if pattern repeats

## 3. Happy Path — Salary Calculation (AC-HP-01 / EARS-CALC-05..07)

- [ ] 3.1 RED: Write `SalaryCalculatorTest#testCalculateBonus_matchingRule` — call `SalaryCalculator.calculateBonus(baseSalary, department, grade, bonusRules)` with a known rule, assert result equals `baseSalary × ratio` rounded HALF_UP; test fails
- [ ] 3.2 GREEN: Implement `SalaryCalculator.calculateBonus(...)` with map lookup and `BigDecimal` multiply + HALF_UP scale; test passes
- [ ] 3.3 REFACTOR: Add `SalaryCalculatorTest#testCalculateBonus_noMatchingRule` asserting result is `BigDecimal.ZERO`

- [ ] 3.4 RED: Write `SalaryCalculatorTest#testCalculateGrossPay` — assert `grossPay = baseSalary + bonus`; test fails
- [ ] 3.5 GREEN: Implement `SalaryCalculator.calculateGrossPay(baseSalary, bonus)`; test passes
- [ ] 3.6 REFACTOR: No-op if clean; otherwise extract shared `scale2(BigDecimal)` rounding helper used by all monetary methods

- [ ] 3.7 RED: Write `SalaryCalculatorTest` with one test per tax tier (8 cases: no tax + 7 tiers) using table-driven `@MethodSource`; all fail because `calculateIncomeTax` is a stub
- [ ] 3.8 GREEN: Implement `SalaryCalculator.calculateIncomeTax(grossPay)` using the 7-tier bracket table with quick-deduction formula; all 8 tests pass
- [ ] 3.9 REFACTOR: Extract bracket table as a static `List<TaxBracket>` record; add boundary-value test cases (exactly 3000, 12000, 25000, etc.)

- [ ] 3.10 RED: Write `SalaryCalculatorTest#testCalculateNetPay` — assert `netPay = grossPay − incomeTax`; test fails
- [ ] 3.11 GREEN: Implement `SalaryCalculator.calculateNetPay(grossPay, incomeTax)`; test passes
- [ ] 3.12 REFACTOR: Add `SalaryCalculatorTest#testFullCalculation_endToEnd` combining bonus → gross → tax → net for a realistic salary figure; verify all values to 2 d.p.

## 4. Happy Path — CSV Output (AC-HP-01 / EARS-OUT-01, EARS-OUT-03, EARS-RPT-01)

- [ ] 4.1 RED: Write `CsvWriterTest#testWritePayroll_headerAndOneRow` using `@TempDir` — create one `PayrollRecord`, call `CsvWriter.write(records, outputDir, yearMonth)`, read back the file, assert header row and data row content; test fails
- [ ] 4.2 GREEN: Implement `CsvWriter.write(List<PayrollRecord>, Path outputDir, YearMonth)` using `CSVPrinter`; write canonical header then one row per record with monetary fields formatted to 2 d.p.; test passes
- [ ] 4.3 REFACTOR: Add `CsvWriterTest#testWritePayroll_outputDirectoryCreatedIfAbsent` verifying that `CsvWriter` creates the output directory when it does not exist

## 5. Happy Path — End-to-End Integration (AC-HP-01)

- [ ] 5.1 RED: Write `PayrollProcessorTest#testFullPipeline_happyPath` — create all three fixture CSVs in `@TempDir`, invoke `PayrollProcessor.process(employeesPath, bonusRulesPath, attendancePath, outputDir)`, assert output file exists, has correct header, and one data row per employee with correct values; test fails
- [ ] 5.2 GREEN: Implement `PayrollProcessor.process(...)` orchestrating `CsvReader` → `SalaryCalculator` → `CsvWriter` → print summary; test passes
- [ ] 5.3 REFACTOR: Extract `ProcessingSummary` printing into its own `printSummary(ProcessingSummary)` method; verify summary output contains processed count, skipped count, warnings, and output path

## 6. Sad Path — Missing Input File (AC-SP-01 / EARS-IN-04, EARS-IN-05)

- [ ] 6.1 RED: Write `PayrollProcessorTest#testMissingEmployeesFile` — pass a non-existent path for `employees.csv`, assert that processing throws a domain exception (or returns early) and that no output file is created in `@TempDir`; test fails
- [ ] 6.2 GREEN: Implement pre-flight file-existence check in `PayrollProcessor.process(...)` — collect all missing paths, print a consolidated error message, and abort without creating output; test passes
- [ ] 6.3 REFACTOR: Add tests for missing `bonus_rules.csv` and missing `attendance.csv`; confirm the error message names the specific missing file(s)

## 7. Sad Path — Missing Required Column Header (AC-SP-02 / EARS-IN-06)

- [ ] 7.1 RED: Write `CsvReaderTest#testReadEmployees_missingBaseSalaryColumn` — create `employees.csv` without `base_salary` header, call `CsvReader.readEmployees(path)`, assert a `MissingColumnException` (or equivalent) is thrown with message containing the file name and column name; test fails
- [ ] 7.2 GREEN: Implement column-presence validation in each `CsvReader.read*` method using `parser.getHeaderMap().containsKey(columnName)`; throw `MissingColumnException` with file name + column name on failure; test passes
- [ ] 7.3 REFACTOR: Add parallel tests for missing columns in `bonus_rules.csv` (`bonus_ratio`) and `attendance.csv` (`days_worked`); validate that `PayrollProcessor` propagates these exceptions as console error messages and exits without output file

## 8. Sad Path — Non-numeric Field Value (AC-SP-03 / EARS-IN-07)

- [ ] 8.1 RED: Write `CsvReaderTest#testReadEmployees_nonNumericBaseSalary` — create `employees.csv` with one row having `base_salary = "abc"` and one valid row, call `CsvReader.readEmployees(path, summary)`, assert: list contains only the valid employee, `summary.skippedCount == 1`, and a WARN log entry was emitted; test fails
- [ ] 8.2 GREEN: Wrap numeric field parsing in a `try/catch (NumberFormatException)` inside `CsvReader.readEmployees`; on catch, log WARN with file name + row number + field value, increment `ProcessingSummary.skippedCount`, and continue to next row; test passes
- [ ] 8.3 REFACTOR: Add `PayrollProcessorTest#testSkippedRowsReflectedInSummary` — full pipeline test where one employee row is invalid; assert summary prints `skipped = 1`; verify output CSV contains only valid employees
