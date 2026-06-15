## Why

HR and finance teams at enterprises spend significant time each month manually performing cross-table salary calculations in Excel — a process that is slow, error-prone, and difficult to audit. This tool automates the end-to-end payroll calculation pipeline so that monthly payroll processing becomes a single CLI command instead of hours of manual spreadsheet work.

## What Changes

- **New**: Standalone Maven sub-module `payroll-csv-processor/` added under the commons-csv repository root.
- **New**: CLI entry point that accepts three input CSV paths (employees, bonus rules, attendance) and an output directory.
- **New**: CSV reading layer using `commons-csv` (`CSVFormat.DEFAULT.withFirstRecordAsHeader()`) with column-presence validation and row-level error tolerance.
- **New**: Salary calculation engine applying Chinese individual income tax progressive brackets (7-tier, 5000 CNY threshold), bonus computation from department/grade rules, and half-up rounding to 2 decimal places.
- **New**: CSV writing layer using `CSVPrinter` producing `payroll_YYYY_MM.csv` with a canonical header row.
- **New**: Run-summary report printed to console on completion (processed count, skipped count, warnings, output paths).

## Capabilities

### New Capabilities

- `payroll-csv-input`: Reading and validating three input CSV files (employees, bonus rules, attendance); aborting on missing files or missing required columns; skipping and warning on rows with non-numeric numeric fields.
- `payroll-salary-calculation`: Computing bonus from rules, gross pay, individual income tax (Chinese 7-tier progressive brackets, 5000 CNY deduction), and net pay; rounding to 2 decimal places.
- `payroll-csv-output`: Writing `payroll_YYYY_MM.csv` with a header row and one canonical row per employee; printing a run-summary to the console.

### Modified Capabilities

<!-- None — this is a brand-new sub-module; no existing commons-csv specs are changing. -->

## Impact

- **New Maven sub-module**: `payroll-csv-processor/pom.xml` (independent build, not part of parent aggregator).
- **Dependencies added** (to sub-module only): `commons-csv 1.14.1-SNAPSHOT` (local), JUnit 5, AssertJ, SLF4J + Logback.
- **No changes** to existing commons-csv library source, tests, or configuration.
