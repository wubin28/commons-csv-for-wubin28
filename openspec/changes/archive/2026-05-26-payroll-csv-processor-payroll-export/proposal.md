## Why

HR 专员和薪资计算人员每月需要手工处理多个 Excel/CSV 文件完成薪资核算，流程繁琐、易出错且无法自动化批量处理。通过构建基于 Apache Commons CSV 的薪资批量处理工具，可实现输入 CSV 自动解析、奖金计算、个税扣除及工资条和部门汇总 CSV 导出，从而消除手工操作、提升准确性。

## What Changes

- **新增** `PayrollProcessor`：读取 `employees.csv`、`bonus_rules.csv`、`attendance.csv`，计算应发工资（基本工资 + 奖金）、个税（按中国个税阶梯税率）、实发工资（应发 - 个税），输出 `payroll_YYYY_MM.csv`
- **新增** `DepartmentSummaryExporter`：按部门汇总实发工资合计，输出部门汇总 CSV
- **新增** `CsvInputValidator`：在解析前校验文件是否存在、header 是否完整、列名是否重复；在解析中校验字段是否为空或非数字，输出行级错误报告，不崩溃

## Capabilities

### New Capabilities

- `payroll-processing`: 读取三个输入 CSV，计算应发工资、个税（BigDecimal 精确计算）、实发工资，生成 `payroll_YYYY_MM.csv` 工资条
- `payroll-export`: 将计算结果通过 CSVPrinter 写出员工工资条 CSV 和部门汇总 CSV
- `csv-input-validation`: 处理文件缺失、缺少 header、重复列名、部门字段为空、工资字段非数字等异常，输出行级错误报告，不崩溃、不生成不完整输出

### Modified Capabilities

（无已有 capability 的需求变更）

## Impact

- **新增源文件**：`src/main/java/` 下新增 `PayrollProcessor`、`TaxCalculator`、`BonusCalculator`、`DepartmentSummaryExporter`、`CsvInputValidator` 等类
- **新增测试**：`src/test/java/` 下新增对应集成测试和单元测试（JUnit 5 + AssertJ）
- **依赖**：已有 `commons-csv` 依赖，无需新增 Maven 依赖
- **输出文件**：运行时生成 `payroll_YYYY_MM.csv`（工资条）和 `department_summary_YYYY_MM.csv`（部门汇总）
