# Spec: payroll-salary-calculation

## Purpose

Defines requirements for computing each employee's bonus, gross pay, individual income tax (using China's 7-tier progressive brackets), and net pay.

## Requirements

### Requirement: Calculate bonus from rules
The system SHALL compute each employee's bonus by looking up the (department, performance_grade) pair in the bonus rules and multiplying the employee's `base_salary` by the corresponding `bonus_ratio`.

#### Scenario: Matching bonus rule exists
- **WHEN** an employee's department and performance_grade match a row in bonus_rules
- **THEN** bonus = base_salary × bonus_ratio, rounded to 2 decimal places (HALF_UP)

#### Scenario: No matching bonus rule for employee
- **WHEN** no bonus rule row matches the employee's department and performance_grade combination
- **THEN** bonus is set to 0.00 and a WARN log entry is emitted identifying the employee and the unmatched key

### Requirement: Calculate gross pay
The system SHALL compute gross pay as: `gross_pay = base_salary + bonus`.

#### Scenario: Gross pay computed correctly
- **WHEN** base_salary and bonus are both known
- **THEN** gross_pay = base_salary + bonus, rounded to 2 decimal places (HALF_UP)

### Requirement: Calculate individual income tax using Chinese 7-tier progressive brackets
The system SHALL calculate individual income tax by applying China's 7-tier progressive tax brackets to `taxable_income = gross_pay − 5000 CNY` (floor at 0).

Tax brackets (monthly, CNY):

| Tier | Upper bound of taxable income | Rate | Quick deduction |
|---|---|---|---|
| 1 | 3,000 | 3% | 0 |
| 2 | 12,000 | 10% | 210 |
| 3 | 25,000 | 20% | 1,410 |
| 4 | 35,000 | 25% | 2,660 |
| 5 | 55,000 | 30% | 4,410 |
| 6 | 80,000 | 35% | 7,160 |
| 7 | ∞ | 45% | 15,160 |

Formula: `income_tax = taxable_income × rate − quick_deduction`, rounded to 2 decimal places (HALF_UP).

#### Scenario: Gross pay at or below 5000 CNY (no tax)
- **WHEN** gross_pay ≤ 5000
- **THEN** income_tax = 0.00

#### Scenario: Gross pay falls in tier 1 (taxable income 1–3000)
- **WHEN** taxable_income is between 1 and 3000 inclusive
- **THEN** income_tax = taxable_income × 3% − 0, rounded HALF_UP to 2 decimal places

#### Scenario: Gross pay falls in tier 2 (taxable income 3001–12000)
- **WHEN** taxable_income is between 3001 and 12000 inclusive
- **THEN** income_tax = taxable_income × 10% − 210, rounded HALF_UP to 2 decimal places

#### Scenario: Gross pay falls in tier 7 (taxable income > 80000)
- **WHEN** taxable_income exceeds 80000
- **THEN** income_tax = taxable_income × 45% − 15160, rounded HALF_UP to 2 decimal places

### Requirement: Calculate net pay
The system SHALL compute net pay as: `net_pay = gross_pay − income_tax`.

#### Scenario: Net pay computed correctly
- **WHEN** gross_pay and income_tax are both known
- **THEN** net_pay = gross_pay − income_tax, rounded to 2 decimal places (HALF_UP)

### Requirement: Round all monetary values to 2 decimal places
The system SHALL apply HALF_UP rounding to all monetary results (bonus, gross_pay, income_tax, net_pay) using `BigDecimal.setScale(2, RoundingMode.HALF_UP)`.

#### Scenario: Rounding applied to computed values
- **WHEN** any monetary computation produces more than 2 decimal places
- **THEN** the stored value is rounded HALF_UP to exactly 2 decimal places
