# Spec: payroll-csv-output

## Purpose

Defines requirements for writing the processed payroll results to a CSV output file and printing a run-summary to the console.

## Requirements

### Requirement: Write payroll CSV to output directory
The system SHALL write a UTF-8 encoded CSV file named `payroll_YYYY_MM.csv` (where YYYY_MM is the current system year and month) to the specified output directory. The file SHALL contain one row per successfully processed employee.

#### Scenario: Output file is created with correct name
- **WHEN** calculations complete successfully for at least one employee
- **THEN** a file named `payroll_<YYYY>_<MM>.csv` (zero-padded month) is created in the output directory

#### Scenario: Output directory does not exist
- **WHEN** the specified output directory path does not exist
- **THEN** the system creates the directory (including parent directories) before writing the output file

### Requirement: Output CSV contains a canonical header row
The system SHALL write the following header as the first row of `payroll_YYYY_MM.csv`, in exactly this order: `employee_id`, `name`, `department`, `base_salary`, `bonus`, `gross_pay`, `income_tax`, `net_pay`.

#### Scenario: Header row is first line
- **WHEN** the output CSV is written
- **THEN** the first record in the file contains exactly the 8 canonical column names in the specified order

### Requirement: Output CSV contains one data row per processed employee
The system SHALL write one data row per successfully processed employee, with fields in the canonical order: employee_id, name, department, base_salary, bonus, gross_pay, income_tax, net_pay. All monetary fields SHALL be formatted to exactly 2 decimal places.

#### Scenario: Monetary values are formatted to 2 decimal places
- **WHEN** a payroll row is written
- **THEN** base_salary, bonus, gross_pay, income_tax, and net_pay are each written as a decimal string with exactly 2 digits after the decimal point (e.g., `10000.00`)

#### Scenario: Skipped employees are excluded from output
- **WHEN** one or more employee rows were skipped due to invalid data
- **THEN** only successfully processed employees appear in the output CSV

### Requirement: Print run-summary to console on completion
The system SHALL print a human-readable run-summary to stdout after processing is complete, containing: total employees processed, total records skipped, total warnings emitted, and the absolute path of the generated output file.

#### Scenario: Summary printed after successful run
- **WHEN** processing completes (with or without skipped rows)
- **THEN** stdout contains: number of employees processed, number of records skipped, number of warnings, and the path of the generated payroll CSV

#### Scenario: Summary shows zero skipped when all rows are valid
- **WHEN** all input rows are valid and no rows are skipped
- **THEN** the summary reports skipped = 0 and warnings = 0
