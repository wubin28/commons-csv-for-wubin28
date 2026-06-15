# 如何用 OpenSpec + TDD 开发 payroll-csv-processor 用户故事

> 适用环境：Claude Code + claude-sonnet-4.6 + OpenSpec（已执行 `openspec init`）  
> 代码库：commons-csv（wubin28 fork，分支 2026-06-15-openspec-ears-claudecode-macos）  
> 目标：用 red-green-refactor TDD 驱动 payroll-csv-processor Java 应用的"员工薪资计算与工资条导出"故事  
> 生成日期：2026-06-15

---

## 整体工作流程概览

```
/openspec-propose <提示词>
        │
        ▼
  生成 3 个 artifacts
  ┌──────────────┐
  │ proposal.md  │  ← 做什么、为什么
  │ design.md    │  ← 技术方案
  │ tasks.md     │  ← TDD 任务清单（Red→Green→Refactor）
  └──────────────┘
        │
        ▼
/openspec-apply <提示词>
        │
        ▼
  逐任务执行 TDD
  ┌──────────────────────────────────────┐
  │ 每个 task：                          │
  │  RED    → 先写失败的测试             │
  │  GREEN  → 写最少生产代码让测试通过   │
  │  REFACTOR → 重构，测试仍绿           │
  └──────────────────────────────────────┘
        │
        ▼
/openspec-archive <提示词>
        │
        ▼
  归档变更，更新主 specs
```

---

## 第一步：`/openspec-propose` — 生成变更提案与 TDD 任务清单

### 作用

- 在 `openspec/changes/payroll-csv-processor/` 下创建：
  - `proposal.md`：用户故事、验收条件、EARS 需求
  - `design.md`：项目结构、类设计、CSV 读写方案（基于 commons-csv）
  - `tasks.md`：按 TDD red-green-refactor 节奏拆分的任务清单

### 复制粘贴此提示词：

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

---

## 第二步：`/openspec-apply` — 按 TDD 节奏逐任务实现

### 作用

- 读取 `tasks.md` 中的任务清单
- 按 red-green-refactor 顺序执行每个任务
- 每个子步骤后运行 `mvn test`（仅测试 payroll-csv-processor 模块）验证红/绿状态
- 完成所有任务后报告结果

### 复制粘贴此提示词：

```
/openspec-apply payroll-csv-processor

请按照 tasks.md 中的任务清单，用严格的 TDD red-green-refactor 节奏实现 payroll-csv-processor。

## 执行规则

**RED 阶段**（每个 RED 任务）：
1. 仅写测试代码，不写任何生产代码
2. 运行 mvn test -pl payroll-csv-processor 确认测试编译失败或运行失败（红灯）
3. 展示失败信息，确认是预期失败后进入 GREEN

**GREEN 阶段**（每个 GREEN 任务）：
1. 写最少的生产代码让上一步的测试通过
2. 不超出测试要求的范围（不做"聪明的"预实现）
3. 运行 mvn test -pl payroll-csv-processor 确认测试通过（绿灯）
4. 展示通过信息后进入 REFACTOR

**REFACTOR 阶段**（每个 REFACTOR 任务）：
1. 在测试保持绿灯的前提下重构生产代码（命名、提取方法、消除重复）
2. 运行 mvn test -pl payroll-csv-processor 确认重构后测试仍绿
3. 如无需重构则说明理由，直接进入下一个 RED

## 任务执行顺序

严格按 tasks.md 顺序执行，每个任务完成后标记为 done。

## 测试文件约定

- 测试类放在 payroll-csv-processor/src/test/java/com/example/payroll/
- 测试 CSV 文件使用 JUnit 5 的 @TempDir 动态生成，不依赖 src/test/resources 中的固定文件
- 每个测试方法覆盖一个验收条件（AC-HP-01、AC-SP-01、AC-SP-02、AC-SP-03）

## 生产代码约定

- 生产代码放在 payroll-csv-processor/src/main/java/com/example/payroll/
- 使用 commons-csv 的 CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build() 读取 CSV
- 使用 CSVPrinter 写出 CSV
- 个税计算按中国现行 7 档累进税率，起征点 5000 元/月
- 所有金额用 BigDecimal 计算，HALF_UP 舍入，保留 2 位小数

## 完成标准

所有任务执行完毕后，运行以下命令确认全部通过：
mvn test -pl payroll-csv-processor

然后输出运行摘要：共完成多少个测试、覆盖哪些验收条件。
```

---

## 第三步：`/openspec-archive` — 归档变更

### 作用

- 将 `openspec/changes/payroll-csv-processor/` 中的 delta specs 合并回 `openspec/specs/`
- 将变更目录移动到 `openspec/changes/archive/`
- 保留完整的变更历史

### 复制粘贴此提示词：

```
/openspec-archive payroll-csv-processor

payroll-csv-processor 的所有任务已全部完成，测试全部通过。请执行归档操作：

1. 将 openspec/changes/payroll-csv-processor/specs/ 下的 delta specs 合并到 openspec/specs/ 主规格文件中（如果存在的话）
2. 将 openspec/changes/payroll-csv-processor/ 整个目录归档到 openspec/changes/archive/ 下，并以今天日期 2026-06-15 作为前缀命名
3. 归档完成后，列出 openspec/specs/ 目录的最终内容，确认规格文件已更新
4. 输出归档摘要：变更名称、归档路径、归档时间
```

---

## 执行前的检查清单

在开始第一步之前，请确认以下条件均已满足：

- [ ] `openspec init` 已执行（已确认，项目根目录存在 `openspec/` 目录）
- [ ] commons-csv 本身可以正常构建：`mvn test` 在项目根目录通过
- [ ] 当前分支为 `2026-06-15-openspec-ears-claudecode-macos`
- [ ] Claude Code 正在使用 claude-sonnet-4.6 模型

---

## 关键注意事项

### 关于 commons-csv 与 payroll-csv-processor 的关系

```
commons-csv/                          ← 本仓库根目录
├── src/                              ← commons-csv 库源码（不要修改）
├── pom.xml                           ← 父 pom（不要修改）
├── openspec/                         ← OpenSpec 配置目录
│   ├── config.yaml
│   ├── specs/
│   └── changes/
│       └── payroll-csv-processor/    ← /openspec-propose 创建此目录
│           ├── proposal.md
│           ├── design.md
│           └── tasks.md
└── payroll-csv-processor/            ← /openspec-apply 创建此目录
    ├── pom.xml                       ← 独立 Maven 模块
    └── src/
        ├── main/java/com/example/payroll/
        └── test/java/com/example/payroll/
```

payroll-csv-processor 是一个独立的 Maven 子模块（不加入父 pom 的 modules 列表），在 pom.xml 中通过 `<dependency>` 引用本地已构建的 commons-csv jar，或使用 `<systemPath>` 指向本地 Maven 仓库中的 commons-csv。

### 关于 TDD 节奏的坚持

`/openspec-apply` 的提示词中明确要求每个子步骤后必须运行 mvn test 验证红绿状态。如果 AI 跳过了这一步直接进入下一阶段，请在对话中补充：

> 请先运行 `mvn test -pl payroll-csv-processor` 确认当前是红灯还是绿灯，再继续。

### 关于个税计算规则

中国现行个人所得税 7 档累进税率（综合所得，月度预扣）：

| 月应纳税所得额（元）| 税率 | 速算扣除数 |
|---|---|---|
| 不超过 3,000 | 3% | 0 |
| 3,001 ~ 12,000 | 10% | 210 |
| 12,001 ~ 25,000 | 20% | 1,410 |
| 25,001 ~ 35,000 | 25% | 2,660 |
| 35,001 ~ 55,000 | 30% | 4,410 |
| 55,001 ~ 80,000 | 35% | 7,160 |
| 超过 80,000 | 45% | 15,160 |

月应纳税所得额 = 应发工资 - 5,000（起征点）- 三险一金（本示例简化为 0）

---

## 完整执行流程示意

```
步骤 1  输入 /openspec-propose <提示词>
        │
        ├─ AI 创建 openspec/changes/payroll-csv-processor/
        ├─ 生成 proposal.md（用户故事 + AC + EARS）
        ├─ 生成 design.md（项目结构 + 类设计 + commons-csv 用法）
        └─ 生成 tasks.md（TDD 任务清单，RED/GREEN/REFACTOR 三段式）

步骤 2  检视 tasks.md，确认任务拆分合理后输入 /openspec-apply <提示词>
        │
        ├─ Task 1: 项目骨架（Maven pom.xml + 目录结构）
        │   └─ 特殊：骨架任务不需要 RED，直接创建文件
        │
        ├─ Task 2: AC-HP-01 Happy Path
        │   ├─ RED: 写 PayrollProcessorTest#testHappyPath（失败）
        │   ├─ GREEN: 实现 PayrollProcessor、CsvReader、SalaryCalculator、CsvWriter
        │   └─ REFACTOR: 提取常量、改善命名
        │
        ├─ Task 3: AC-SP-01 文件不存在
        │   ├─ RED: 写 PayrollProcessorTest#testFileNotFound（失败）
        │   ├─ GREEN: 添加文件存在性校验
        │   └─ REFACTOR: 统一错误处理方式
        │
        ├─ Task 4: AC-SP-02 缺少必填列
        │   ├─ RED: 写 CsvReaderTest#testMissingRequiredColumn（失败）
        │   ├─ GREEN: 添加列头校验逻辑
        │   └─ REFACTOR: 提取校验方法
        │
        └─ Task 5: AC-SP-03 非法数值
            ├─ RED: 写 CsvReaderTest#testInvalidNumericValue（失败）
            ├─ GREEN: 添加数值解析异常捕获 + 警告日志 + 跳过逻辑
            └─ REFACTOR: 提取 parseDecimal 工具方法

步骤 3  所有测试通过后输入 /openspec-archive <提示词>
        │
        └─ 归档到 openspec/changes/archive/2026-06-15-payroll-csv-processor/
```

---

*文档生成日期：2026-06-15*  
*适用：OpenSpec spec-driven schema + Claude Code claude-sonnet-4.6*
