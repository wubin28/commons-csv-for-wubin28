# Spec: payroll-csv-input

## Purpose

Defines requirements for reading and validating the three CSV input files used by the payroll processor: `employees.csv`, `bonus_rules.csv`, and `attendance.csv`.

## Requirements

### Requirement: Read employee CSV
The system SHALL read employee data from a UTF-8 encoded CSV file (`employees.csv`) with a header row containing at minimum: `employee_id`, `name`, `department`, `base_salary`, `hire_date`.

#### Scenario: Valid employees CSV is read successfully
- **WHEN** `employees.csv` exists and contains valid header and data rows
- **THEN** the system parses all rows and returns a list of employee records with all fields populated

#### Scenario: employees.csv path does not exist
- **WHEN** the specified `employees.csv` path does not refer to an existing file
- **THEN** the system aborts immediately and prints an error message identifying the missing file path, without generating any output files

#### Scenario: employees.csv is missing a required column header
- **WHEN** `employees.csv` exists but its header row does not contain `base_salary`
- **THEN** the system aborts and prints an error message stating the file name and the missing column name, without generating any output files

#### Scenario: employees.csv data row contains non-numeric base_salary
- **WHEN** a data row in `employees.csv` has a non-numeric value (e.g., `"abc"`) in the `base_salary` field
- **THEN** the system skips that row, emits a WARN log entry with the file name, row number, field name, and raw value, increments the skipped-record counter, and continues processing remaining rows

### Requirement: Read bonus rules CSV
The system SHALL read bonus rules from a CSV file (`bonus_rules.csv`) with a header row containing at minimum: `department`, `performance_grade`, `bonus_ratio`.

#### Scenario: Valid bonus_rules CSV is read successfully
- **WHEN** `bonus_rules.csv` exists and contains valid header and data rows
- **THEN** the system parses all rows and returns a map of (department, performance_grade) → bonus_ratio

#### Scenario: bonus_rules.csv path does not exist
- **WHEN** the specified `bonus_rules.csv` path does not refer to an existing file
- **THEN** the system aborts immediately and prints an error message identifying the missing file, without generating any output files

#### Scenario: bonus_rules.csv is missing a required column header
- **WHEN** `bonus_rules.csv` exists but its header row does not contain `bonus_ratio`
- **THEN** the system aborts and prints an error message stating the file name and the missing column name

### Requirement: Read attendance CSV
The system SHALL read attendance records from a CSV file (`attendance.csv`) with a header row containing at minimum: `employee_id`, `days_worked`, `days_on_leave`.

#### Scenario: Valid attendance CSV is read successfully
- **WHEN** `attendance.csv` exists and contains valid header and data rows
- **THEN** the system parses all rows and returns a map of employee_id → attendance record

#### Scenario: attendance.csv path does not exist
- **WHEN** the specified `attendance.csv` path does not refer to an existing file
- **THEN** the system aborts immediately and prints an error message identifying the missing file, without generating any output files

#### Scenario: attendance.csv is missing a required column header
- **WHEN** `attendance.csv` exists but its header row does not contain `days_worked`
- **THEN** the system aborts and prints an error message stating the file name and the missing column name

### Requirement: Validate all input files before processing
The system SHALL validate that all three input CSV files exist and are readable before beginning any calculation.

#### Scenario: All three input files are present and readable
- **WHEN** all three file paths point to readable files
- **THEN** the system proceeds to the calculation phase without error

#### Scenario: One or more input files are missing at startup
- **WHEN** one or more of the three input file paths do not exist
- **THEN** the system reports all missing files in a single error message and aborts without generating any output files
