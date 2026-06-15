# 企业员工薪资批量处理工具 — 用户故事、验收条件与 EARS 需求

---

## 一、用户故事（User Story）

**作为** 企业 HR 专员或财务人员，  
**我想** 通过一个自动化工具，读取 HR 系统导出的员工信息 CSV、管理层配置的奖金规则 CSV 和考勤系统导出的出勤记录 CSV，按规则自动计算每位员工的奖金和个税，并生成工资条 CSV 和部门汇总 CSV，  
**以便** 我无需手工在 Excel 中进行繁琐的跨表计算，能够快速、准确地完成每月薪资核算，并将结果直接导入银行代发系统和财务系统完成出账。

---

## 二、BDD 风格验收条件（Acceptance Criteria）

### Happy Path（正常路径）

---

#### AC-HP-01：正常完成单月薪资计算并生成工资条

**Given** 存在有效的 `employees.csv`（含工号、姓名、部门、基本工资、入职日期），  
　　　有效的 `bonus_rules.csv`（含部门、绩效等级、奖金比例），  
　　　有效的 `attendance.csv`（含工号、出勤天数、请假天数），  
**When** 运行薪资批量处理工具，指定上述三个文件路径和输出目录，  
**Then** 在输出目录中生成 `payroll_YYYY_MM.csv`，  
　　　每条记录包含：工号、姓名、部门、基本工资、奖金、应发工资、个税、实发工资，  
　　　数值精确到分（保留 2 位小数），  
　　　文件包含标题行，字段顺序与规范一致。

---

#### AC-HP-02：正常生成部门汇总报表

**Given** 薪资计算已成功完成（见 AC-HP-01），  
**When** 工具处理完毕，  
**Then** 在同一输出目录中生成 `dept_summary.csv`，  
　　　每行对应一个部门，包含：部门名称、人数、基本工资总额、奖金总额、个税总额、实发工资总额，  
　　　所有部门均出现，数值与 `payroll_YYYY_MM.csv` 中对应数据汇总一致。

---

#### AC-HP-03：奖金计算规则正确应用

**Given** `bonus_rules.csv` 中某部门"技术部"的绩效 A 等奖金比例为 20%，  
　　　`employees.csv` 中员工张三属于技术部，基本工资为 10,000 元，绩效等级为 A，  
　　　出勤无异常（满勤），  
**When** 工具执行计算，  
**Then** 张三的奖金 = 10,000 × 20% = 2,000 元，  
　　　应发工资 = 10,000 + 2,000 = 12,000 元，  
　　　并按国家个税规定计算个税后写入工资条。

---

#### AC-HP-04：考勤缺勤扣款正确计算

**Given** 员工李四基本工资为 6,000 元，当月应出勤 22 天，实际出勤 20 天（请假 2 天），  
**When** 工具执行计算，  
**Then** 李四实际基本工资 = 6,000 × (20/22) ≈ 5,454.55 元（精确到分），  
　　　奖金和个税在调整后基本工资基础上计算，  
　　　工资条中体现扣款后的应发工资。

---

#### AC-HP-05：CSV 输出文件可被下游系统直接导入

**Given** 工具成功生成 `payroll_YYYY_MM.csv`，  
**When** 将该文件上传至银行代发系统或导入 Excel，  
**Then** 文件编码为 UTF-8（含 BOM 或无 BOM，视配置），  
　　　字段用英文逗号分隔，字符串字段在含特殊字符时自动加引号，  
　　　数字字段不含千分位符号，日期字段格式为 `YYYY-MM-DD`。

---

### Sad Path（异常路径）

---

#### AC-SP-01：输入文件不存在

**Given** 工具启动时指定的 `employees.csv` 路径不存在，  
**When** 运行工具，  
**Then** 工具立即终止，  
　　　在控制台或日志中输出明确的错误信息，说明哪个文件路径不存在，  
　　　不生成任何输出 CSV 文件。

---

#### AC-SP-02：CSV 文件格式错误（缺少必填列）

**Given** `employees.csv` 中缺少"基本工资"列（列头不存在），  
**When** 工具尝试解析该文件，  
**Then** 工具终止处理，  
　　　输出错误信息，指明文件名和缺失的列名，  
　　　不生成任何部分结果文件，避免下游系统导入不完整数据。

---

#### AC-SP-03：员工数据行包含非法数值

**Given** `employees.csv` 中某行"基本工资"字段值为 `"abc"`（非数字），  
**When** 工具读取并处理该行，  
**Then** 工具跳过该行并记录警告日志（含行号和字段值），  
　　　继续处理其余有效行，  
　　　在最终运行摘要中汇报跳过的记录数量。

---

#### AC-SP-04：奖金规则中部门未匹配

**Given** `employees.csv` 中某员工属于"市场部"，  
　　　但 `bonus_rules.csv` 中不存在"市场部"的奖金规则，  
**When** 工具执行奖金计算，  
**Then** 该员工的奖金视为 0 元，  
　　　工具记录警告日志，说明哪个部门的奖金规则未找到，  
　　　该员工仍正常出现在 `payroll_YYYY_MM.csv` 中，奖金列为 0。

---

#### AC-SP-05：输出目录无写权限

**Given** 指定的输出目录存在，但当前用户对该目录无写权限，  
**When** 工具尝试写出 CSV 文件，  
**Then** 工具输出明确的权限错误提示，包含目录路径，  
　　　终止处理，不产生部分写入文件，  
　　　不抛出未捕获的异常导致堆栈信息暴露给用户。

---

#### AC-SP-06：attendance.csv 与 employees.csv 工号不匹配

**Given** `attendance.csv` 中存在工号 `EMP999`，但该工号在 `employees.csv` 中不存在，  
**When** 工具执行关联匹配，  
**Then** 工具忽略 `attendance.csv` 中无法匹配的孤立记录，  
　　　记录警告日志，说明哪些工号在 `employees.csv` 中未找到，  
　　　在 `employees.csv` 中存在但 `attendance.csv` 中缺失的员工，出勤天数按满勤处理，并记录警告。

---

## 三、EARS 格式需求描述

> **EARS（Easy Approach to Requirements Syntax）模板说明：**
> - **Ubiquitous（无处不在）**：`The <system> shall <action>.`
> - **Event-driven（事件驱动）**：`When <trigger>, the <system> shall <action>.`
> - **State-driven（状态驱动）**：`While <state>, the <system> shall <action>.`
> - **Conditional（条件式）**：`Where <condition>, the <system> shall <action>.`
> - **Unwanted behavior（非预期行为）**：`If <condition>, then the <system> shall <action>.`
> - **Optional（可选功能）**：`Where <feature is included>, the <system> shall <action>.`

---

### 3.1 输入处理需求

**EARS-IN-01**（Ubiquitous）  
The payroll processor shall read employee data from a UTF-8 encoded CSV file (`employees.csv`) containing the columns: employee ID, name, department, base salary, and hire date.

**EARS-IN-02**（Ubiquitous）  
The payroll processor shall read bonus rules from a CSV file (`bonus_rules.csv`) containing the columns: department, performance grade, and bonus ratio.

**EARS-IN-03**（Ubiquitous）  
The payroll processor shall read attendance records from a CSV file (`attendance.csv`) containing the columns: employee ID, days worked, and days on leave.

**EARS-IN-04**（Event-driven）  
When the payroll processor starts, the payroll processor shall validate that all three input CSV files exist and are readable before proceeding with any calculation.

**EARS-IN-05**（If/Then — Unwanted behavior）  
If any required input file is missing or unreadable, then the payroll processor shall abort processing and output a descriptive error message identifying the missing file path, without generating any output files.

**EARS-IN-06**（If/Then — Unwanted behavior）  
If a required column header is absent from an input CSV file, then the payroll processor shall abort processing and report the file name and the missing column name.

**EARS-IN-07**（If/Then — Unwanted behavior）  
If a data row in any input CSV file contains a non-numeric value in a numeric field (e.g., base salary), then the payroll processor shall skip that row, log a warning including the file name, row number, and field value, and continue processing remaining rows.

---

### 3.2 薪资计算需求

**EARS-CALC-01**（Event-driven）  
When processing each employee record, the payroll processor shall calculate the adjusted base salary by multiplying the base salary by the ratio of days worked to total working days in the month.

**EARS-CALC-02**（Event-driven）  
When processing each employee record, the payroll processor shall look up the applicable bonus ratio from `bonus_rules.csv` by matching the employee's department and performance grade.

**EARS-CALC-03**（Conditional）  
Where a matching bonus rule exists for an employee's department and performance grade, the payroll processor shall calculate the bonus as: adjusted base salary × bonus ratio.

**EARS-CALC-04**（If/Then — Unwanted behavior）  
If no bonus rule exists for an employee's department, then the payroll processor shall set that employee's bonus to zero and log a warning identifying the unmatched department.

**EARS-CALC-05**（Ubiquitous）  
The payroll processor shall calculate individual income tax (个人所得税) for each employee according to the current statutory progressive tax brackets applied to taxable income (应发工资 minus the standard deduction threshold).

**EARS-CALC-06**（Ubiquitous）  
The payroll processor shall compute each employee's gross pay (应发工资) as: adjusted base salary + bonus, and net pay (实发工资) as: gross pay − individual income tax.

**EARS-CALC-07**（Ubiquitous）  
The payroll processor shall round all monetary values to two decimal places (分) using half-up rounding.

---

### 3.3 输出生成需求

**EARS-OUT-01**（Event-driven）  
When all employee salary calculations are complete, the payroll processor shall write a payroll slip file named `payroll_YYYY_MM.csv` to the specified output directory, with one row per employee, containing: employee ID, name, department, base salary, bonus, gross pay, individual income tax, and net pay.

**EARS-OUT-02**（Event-driven）  
When all employee salary calculations are complete, the payroll processor shall write a department summary file named `dept_summary.csv` to the specified output directory, with one row per department, containing: department name, employee count, total base salary, total bonus, total individual income tax, and total net pay.

**EARS-OUT-03**（Ubiquitous）  
The payroll processor shall include a header row as the first line in each output CSV file, with column names matching the agreed schema.

**EARS-OUT-04**（Ubiquitous）  
The payroll processor shall produce output CSV files encoded in UTF-8, using comma as the field delimiter, and enclosing fields containing commas, double-quotes, or newlines within double-quote characters.

**EARS-OUT-05**（If/Then — Unwanted behavior）  
If the output directory is not writable, then the payroll processor shall report a permission error identifying the directory path and abort without producing partial output files.

---

### 3.4 关联匹配需求

**EARS-MATCH-01**（If/Then — Unwanted behavior）  
If an employee ID appears in `attendance.csv` but not in `employees.csv`, then the payroll processor shall ignore that attendance record and log a warning identifying the unmatched employee ID.

**EARS-MATCH-02**（If/Then — Unwanted behavior）  
If an employee in `employees.csv` has no matching record in `attendance.csv`, then the payroll processor shall treat that employee as having worked all scheduled days in the month and log a warning identifying the employee ID.

---

### 3.5 运行报告需求

**EARS-RPT-01**（Event-driven）  
When processing is complete, the payroll processor shall output a summary to the console or log file, including: total employees processed, total records skipped due to errors, total warnings, and the paths of all generated output files.

---

*文档生成日期：2026-06-15*  
*适用范围：企业员工薪资批量处理工具 v1.0 需求阶段*
