## Me:

```
/openspec-propose payroll-csv-processor

请为以下用户故事创建完整的 OpenSpec 变更提案，变更名称为 payroll-csv-processor。

## 项目上下文

本项目是一个独立的 Java 命令行应用 payroll-csv-processor，位于 commons-csv 代码库根目录下的子模块（目录 payroll-csv-processor/）。它将 commons-csv 作为核心依赖来读写 CSV 文件。

技术栈：
- Java 11+，Maven 构建
- 核心依赖：commons-csv（本地模块，groupId: org.apache.commons, artifactId: commons-csv, version: 1.14.1-SNAPSHOT）
- 测试框架：JUnit 5 + AssertJ
- 日志：SLF4J + Logback
- 构建工具：Maven（与父 pom 独立，单独 pom.xml）

## 用户故事

**作为** 企业 HR 专员或财务人员，
**我想** 通过一个自动化工具，读取 HR 系统导出的员工信息 CSV、管理层配置的奖金规则 CSV 和考勤系统导出的出勤记录 CSV，按规则自动计算每位员工的奖金和个税，并生成工资条 CSV，
**以便** 我无需手工在 Excel 中进行繁琐的跨表计算，能够快速、准确地完成每月薪资核算，并将结果直接导入银行代发系统和财务系统完成出账。

## 验收条件（BDD 风格）

### Happy Path — AC-HP-01：正常完成单月薪资计算并生成工资条

Given 存在有效的 employees.csv（含工号、姓名、部门、基本工资、入职日期），
      有效的 bonus_rules.csv（含部门、绩效等级、奖金比例），
      有效的 attendance.csv（含工号、出勤天数、请假天数），
When  运行薪资批量处理工具，指定上述三个文件路径和输出目录，
Then  在输出目录中生成 payroll_YYYY_MM.csv，
      每条记录包含：工号、姓名、部门、基本工资、奖金、应发工资、个税、实发工资，
      数值精确到分（保留 2 位小数），
      文件包含标题行，字段顺序与规范一致。

### Sad Path — AC-SP-01：输入文件不存在

Given 工具启动时指定的 employees.csv 路径不存在，
When  运行工具，
Then  工具立即终止，在控制台输出明确错误信息说明哪个文件不存在，不生成任何输出文件。

### Sad Path — AC-SP-02：CSV 文件格式错误（缺少必填列）

Given employees.csv 中缺少"基本工资"列（列头不存在），
When  工具尝试解析该文件，
Then  工具终止处理，输出错误信息指明文件名和缺失列名，不生成任何部分结果文件。

### Sad Path — AC-SP-03：员工数据行包含非法数值

Given employees.csv 中某行"基本工资"字段值为 "abc"（非数字），
When  工具读取并处理该行，
Then  工具跳过该行并记录警告日志（含行号和字段值），继续处理其余有效行，
      在最终运行摘要中汇报跳过的记录数量。

## EARS 格式需求

EARS-IN-01: The payroll processor shall read employee data from a UTF-8 encoded CSV file (employees.csv) containing columns: employee ID, name, department, base salary, and hire date.
EARS-IN-02: The payroll processor shall read bonus rules from a CSV file (bonus_rules.csv) containing columns: department, performance grade, and bonus ratio.
EARS-IN-03: The payroll processor shall read attendance records from a CSV file (attendance.csv) containing columns: employee ID, days worked, and days on leave.
EARS-IN-04: When the payroll processor starts, it shall validate that all three input CSV files exist and are readable before proceeding.
EARS-IN-05: If any required input file is missing or unreadable, the payroll processor shall abort and output a descriptive error message, without generating any output files.
EARS-IN-06: If a required column header is absent from an input CSV file, the payroll processor shall abort and report the file name and the missing column name.
EARS-IN-07: If a data row contains a non-numeric value in a numeric field, the payroll processor shall skip that row, log a warning (file name, row number, field value), and continue processing.
EARS-CALC-05: The payroll processor shall calculate individual income tax for each employee according to progressive tax brackets applied to (gross pay minus standard deduction threshold of 5000 CNY).
EARS-CALC-06: The payroll processor shall compute gross pay as: base salary + bonus, and net pay as: gross pay − income tax.
EARS-CALC-07: The payroll processor shall round all monetary values to two decimal places using half-up rounding.
EARS-OUT-01: When calculations are complete, the payroll processor shall write payroll_YYYY_MM.csv to the output directory, with one row per employee containing: employee ID, name, department, base salary, bonus, gross pay, income tax, and net pay.
EARS-OUT-03: The payroll processor shall include a header row as the first line in each output CSV file.
EARS-RPT-01: When processing is complete, the payroll processor shall output a summary including: total employees processed, total records skipped, total warnings, and paths of generated output files.

## tasks.md 的要求

请将 tasks.md 按照 TDD red-green-refactor 节奏来组织任务，具体要求：

1. 每个功能点拆分为 3 个子任务：RED（写失败测试）、GREEN（写最少生产代码）、REFACTOR（重构）
2. 任务顺序：先覆盖 AC-HP-01（happy path），再依次覆盖 AC-SP-01、AC-SP-02、AC-SP-03（sad paths）
3. 每个任务包含：任务描述、对应的验收条件 ID、需要创建/修改的文件
4. 第一组任务（task 1.x）应为项目骨架搭建：创建 Maven 子模块、pom.xml、目录结构

## design.md 的要求

请在 design.md 中包含：

1. 项目目录结构（Maven 标准布局）
2. 核心类设计：PayrollProcessor（主入口）、CsvReader（读取）、SalaryCalculator（计算）、CsvWriter（写出）、PayrollRecord（数据模型）、ProcessingSummary（运行摘要）
3. commons-csv 的使用方式：CSVFormat.DEFAULT.withFirstRecordAsHeader() 读取，CSVPrinter 写出
4. 个税计算规则：按中国现行 7 档累进税率（起征点 5000 元）
5. 测试策略：每个类对应一个 JUnit 5 测试类，使用临时目录（@TempDir）管理测试 CSV 文件

```