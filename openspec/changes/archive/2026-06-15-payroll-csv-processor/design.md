## Context

The payroll-csv-processor is a brand-new standalone Maven sub-module living under the commons-csv repository root at `payroll-csv-processor/`. It has no relationship to the parent commons-csv Maven aggregator and is built independently. It consumes `commons-csv 1.14.1-SNAPSHOT` as its only non-test dependency for all CSV I/O.

The tool targets enterprise HR/finance users who currently perform multi-table Excel salary calculations manually each month. It reads three input CSVs, computes salaries, and writes one output CSV.

## Goals / Non-Goals

**Goals:**
- Standalone CLI application runnable as `java -jar payroll-csv-processor.jar`
- Read three UTF-8 CSV inputs: `employees.csv`, `bonus_rules.csv`, `attendance.csv`
- Validate file existence, required column headers, and numeric field values
- Calculate bonus, gross pay, Chinese individual income tax (7-tier progressive, 5000 CNY deduction), and net pay
- Write `payroll_YYYY_MM.csv` to a specified output directory
- Print a run-summary to stdout on completion
- All monetary values rounded to 2 decimal places (HALF_UP)

**Non-Goals:**
- No GUI, web interface, or REST API
- No database persistence
- No support for multi-month batch runs in a single invocation
- No authentication or access control
- No changes to the commons-csv library itself

## Decisions

### D-01: Independent Maven sub-module (not part of parent aggregator)

The `payroll-csv-processor/pom.xml` declares a standalone `<project>` with its own `<groupId>`, `<artifactId>`, and `<version>`. It references `commons-csv` via a local install/snapshot rather than inheriting the parent POM.

**Rationale**: Keeps the processor buildable without the full commons-csv parent toolchain (RAT checks, JApiCmp, etc.) and avoids polluting the library's build pipeline.

**Alternative considered**: Adding as a child in the parent aggregator. Rejected because it would trigger all library-level checks (RAT, checkstyle, SpotBugs) on application code with a different style profile.

### D-02: Six-class design with single-responsibility boundaries

| Class | Responsibility |
|---|---|
| `PayrollProcessor` | CLI entry point; orchestrates the pipeline; prints summary |
| `CsvReader` | Opens and validates CSV files using commons-csv; returns typed domain objects |
| `SalaryCalculator` | Pure-function tax and salary computation; no I/O |
| `CsvWriter` | Writes output CSV using `CSVPrinter` |
| `PayrollRecord` | Immutable data model for one employee's payroll row |
| `ProcessingSummary` | Mutable accumulator: processed/skipped/warning counts and output paths |

**Rationale**: Each class has exactly one reason to change. `SalaryCalculator` contains no I/O so it is trivially testable with plain Java assertions. `CsvReader` and `CsvWriter` are isolated to commons-csv API calls.

### D-03: commons-csv API usage

**Reading**: `CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build()` (equivalent of `withFirstRecordAsHeader()`) — returns a `CSVParser` whose records expose fields by column name.

**Writing**: `CSVFormat.DEFAULT.print(writer)` returns a `CSVPrinter`; write header first via `printRecord(headers...)`, then one `printRecord(fields...)` per employee.

**Rationale**: Using header-mode parsing decouples column order from field access and enables clean missing-column detection via `parser.getHeaderMap().containsKey(columnName)`.

### D-04: Chinese Individual Income Tax — 7-tier progressive brackets (2019+ rules)

Apply to `taxableIncome = grossPay − 5000` (floor at 0):

| Tier | Taxable income (CNY/month) | Rate | Quick deduction |
|---|---|---|---|
| 1 | 0 – 3,000 | 3% | 0 |
| 2 | 3,001 – 12,000 | 10% | 210 |
| 3 | 12,001 – 25,000 | 20% | 1,410 |
| 4 | 25,001 – 35,000 | 25% | 2,660 |
| 5 | 35,001 – 55,000 | 30% | 4,410 |
| 6 | 55,001 – 80,000 | 35% | 7,160 |
| 7 | > 80,000 | 45% | 15,160 |

Formula: `tax = taxableIncome × rate − quickDeduction`, then HALF_UP to 2 decimal places.

**Rationale**: Standard Chinese payroll calculation; widely documented. Using quick-deduction formula avoids iterating tiers.

### D-05: Row-level error tolerance for numeric fields

When a numeric field (e.g., `base_salary`) cannot be parsed, the row is skipped, a `WARN`-level log line is emitted (SLF4J + Logback) containing file name, row number, field name, and raw value, and `ProcessingSummary.skippedCount` is incremented.

Missing required column headers (structural errors) cause an immediate abort — these are not recoverable per-row.

### D-06: Test strategy

- One JUnit 5 test class per production class (e.g., `CsvReaderTest`, `SalaryCalculatorTest`).
- `@TempDir` (`java.nio.file.Path`) manages ephemeral CSV fixtures; no shared test resources.
- AssertJ `assertThat(...)` for fluent assertions.
- `SalaryCalculator` tests use direct method calls (no I/O).
- `CsvReader` / `CsvWriter` tests write fixture CSV strings to `@TempDir` files then invoke the class under test.
- `PayrollProcessor` integration tests drive the full pipeline end-to-end using `@TempDir`.

## Risks / Trade-offs

| Risk | Mitigation |
|---|---|
| `commons-csv 1.14.1-SNAPSHOT` not in local Maven repository | Document prerequisite: run `mvn install` in the commons-csv root first |
| Tax bracket rules change (future legislation) | `SalaryCalculator` isolates all bracket logic; update one method and tests |
| Large input files causing memory pressure | Current design loads all records into memory. Acceptable for typical monthly payroll sizes (< 10k employees). Not a goal to handle millions of rows. |
| Column name casing differences in input CSVs | Define expected column names as constants; document exact expected headers |

## Open Questions

- Should the output filename use the processing month from the data (e.g., max attendance date) or the current wall-clock month? **Current assumption**: current system month at runtime (`YearMonth.now()`).
- Should the tool accept column names in Chinese or English? **Current assumption**: English column names as defined in the EARS requirements.
