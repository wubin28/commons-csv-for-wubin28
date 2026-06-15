/openspec-explore 我是 openspec 新手。你是 openspec 高手。请阅读 openspec 代码库的 REAMED @dialogs/Fission-AI-OpenSpec.md ，并上网搜一下截止 2026 年 6 月 16 日最新的相关信息，然后告诉我该如何使用 openspec 的"/openspec-propose"、"/openspec-apply"、和"/openspec-archive"这 3 个 skill （已经执行"openspec init"进行了安装），在 claude code （搭配 claude sonnet 4.6 大模型）中，来基于 commons-csv 代码库（参见 @dialogs/wubin28-commons-csv.md），用测试驱动开发"red-green-refactor"这种 TDD 的方法，来开发 payroll-csv-processor 这个 java 应用的用户故事"员工薪资计算与工资条导出"，并利用该用户故事所对应的 1 个 happy path 和 3 个 sad path 来生成自动化接口测试，并驱动生产代码的开发。请你给出上述 3 个 skill （"/openspec-propose"、"/openspec-apply"、和"/openspec-archive"）后面各自应该跟着的提示词，以便我能复制粘贴到 claude code 里去使用。请将你的完整回复以 markdown 格式保存到 @dialogs/how-to-apply-openspec-to-payroll-csv-processor-story.md  文件中。

下面是上述用户故事、 1 个 happy path 和 3 个 sad path 的描述： 【 
# 子需求 01：正常完成单月薪资计算并生成工资条

---

## 一、用户故事（User Story）

**作为** 企业 HR 专员或财务人员，  
**我想** 通过一个自动化工具，读取 HR 系统导出的员工信息 CSV、管理层配置的奖金规则 CSV 和考勤系统导出的出勤记录 CSV，按规则自动计算每位员工的奖金和个税，并生成工资条 CSV 和部门汇总 CSV，  
**以便** 我无需手工在 Excel 中进行繁琐的跨表计算，能够快速、准确地完成每月薪资核算，并将结果直接导入银行代发系统和财务系统完成出账。

---

## 二、BDD 风格验收条件（Acceptance Criteria）

### Happy Path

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

### Sad Path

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

## 三、EARS 格式需求描述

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

### 3.2 薪资计算需求（核心部分）

**EARS-CALC-05**（Ubiquitous）  
The payroll processor shall calculate individual income tax (个人所得税) for each employee according to the current statutory progressive tax brackets applied to taxable income (应发工资 minus the standard deduction threshold).

**EARS-CALC-06**（Ubiquitous）  
The payroll processor shall compute each employee's gross pay (应发工资) as: adjusted base salary + bonus, and net pay (实发工资) as: gross pay − individual income tax.

**EARS-CALC-07**（Ubiquitous）  
The payroll processor shall round all monetary values to two decimal places (分) using half-up rounding.

---

### 3.3 输出生成需求（工资条部分）

**EARS-OUT-01**（Event-driven）  
When all employee salary calculations are complete, the payroll processor shall write a payroll slip file named `payroll_YYYY_MM.csv` to the specified output directory, with one row per employee, containing: employee ID, name, department, base salary, bonus, gross pay, individual income tax, and net pay.

**EARS-OUT-03**（Ubiquitous）  
The payroll processor shall include a header row as the first line in each output CSV file, with column names matching the agreed schema.

---

### 3.5 运行报告需求

**EARS-RPT-01**（Event-driven）  
When processing is complete, the payroll processor shall output a summary to the console or log file, including: total employees processed, total records skipped due to errors, total warnings, and the paths of all generated output files.

---

*文档生成日期：2026-06-15*  
*适用范围：企业员工薪资批量处理工具 v1.0 需求阶段 — 子需求 01*

】