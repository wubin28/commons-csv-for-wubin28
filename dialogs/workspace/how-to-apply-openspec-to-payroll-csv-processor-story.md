# 如何用 OpenSpec 在 Copilot CLI 中 TDD 开发 payroll-csv-processor 用户故事

> 作者：GitHub Copilot（Claude Sonnet 4.6）  
> 日期：2026-05-30  
> 适用工具：GitHub Copilot CLI + OpenSpec（已执行 `openspec init` 安装）  
> 目标项目：`payroll-csv-processor`（基于 `commons-csv` 代码库）

---

## 一、OpenSpec 是什么？（30秒理解）

OpenSpec 是一个**规格驱动开发（Spec-Driven Development, SDD）框架**，让 AI 编码助手在写代码之前先对齐规格，避免"一边聊一边猜"的混乱局面。

```
核心哲学：
→ fluid not rigid（流动，不死板）
→ iterative not waterfall（迭代，不瀑布）
→ easy not complex（简单，不复杂）
→ 先规格，后代码，最后归档
```

### 三步工作流

```
┌─────────────────────────────────────────────────────────────────┐
│                     OpenSpec 核心工作流                          │
└─────────────────────────────────────────────────────────────────┘

  /openspec-propose              /openspec-apply           /openspec-archive
       │                               │                          │
       ▼                               ▼                          ▼
  ┌──────────┐                  ┌──────────────┐          ┌──────────────┐
  │ 生成规格  │  ──── 就绪 ────▶ │  实现任务     │ ── 完成 ─▶│   归档变更   │
  │ 文档包   │                  │ (TDD 循环)    │          │   更新主规格  │
  └──────────┘                  └──────────────┘          └──────────────┘
       │                               │
  生成文件：                      对每个任务：
  • proposal.md（是什么&为什么）   • 写失败测试（RED）
  • specs/（验收标准）             • 写最小实现（GREEN）
  • design.md（技术方案）          • 重构（REFACTOR）
  • tasks.md（实现清单）           • 标记 [x] 完成
```

---

## 二、前置准备：更新 `openspec/config.yaml`

在运行任何 skill 之前，建议先更新项目配置，将 Java + commons-csv 的技术栈信息注入所有规格文档，让 AI 生成更精准的内容。

**编辑文件：`openspec/config.yaml`**

```yaml
schema: spec-driven

context: |
  项目名称：payroll-csv-processor
  语言：Java 17+
  构建工具：Maven
  核心依赖：Apache Commons CSV 1.14.1（commons-csv）
  测试框架：JUnit 5 + AssertJ
  开发方法：TDD（Red-Green-Refactor）
  领域：HR 薪资批量处理，跨系统 CSV 数据搬运 + 规则计算 + 导出
  代码库参考：wubin28/commons-csv（Apache Commons CSV 的练习代码库）

rules:
  specs:
    - 使用 Given/When/Then（BDD）格式描述验收标准
    - 每个场景必须对应一个自动化测试方法名（Java 命名规范）
    - 同时覆盖 Happy Path 和 Sad Path
  tasks:
    - 每个任务以 TDD 循环为单位：先写测试（RED），再写实现（GREEN），再重构（REFACTOR）
    - 测试类放在 src/test/java 下，生产代码放在 src/main/java 下
    - 拆分粒度：每个任务最多 2 小时工作量
  design:
    - 包含 commons-csv CSVParser/CSVPrinter 的具体使用示例
    - 标注每个 Sad Path 对应的 commons-csv 异常处理方式
```

---

## 三、第一步：`/openspec-propose` —— 生成规格文档包

### 📋 提示词（可直接复制粘贴）

```
/openspec-propose payroll-csv-processor-payroll-calculation

我要为 payroll-csv-processor 这个 Java 应用开发"员工薪资计算与工资条导出"用户故事。该应用基于 Apache Commons CSV（commons-csv）库处理 CSV 文件的读写。请生成完整的规格文档包（proposal.md、specs/、design.md、tasks.md），并严格按照 TDD red-green-refactor 方法拆分实现任务。

## 用户故事

**作为** HR 专员或薪资计算人员，
**我想** 将员工信息、奖金规则、出勤记录等 CSV 文件上传到薪资批量处理工具，由工具自动完成奖金计算、个税扣除，并导出每位员工的工资条 CSV 和按部门汇总的 CSV，
**以便** 无需手工填写 Excel 或依赖财务系统直连，就能准时、准确地完成每月薪资核算，并将结果交付财务部门和银行代发系统。

## 验收标准（BDD 风格）

### Happy Path

**AC-H1：正常员工数据的薪资计算与工资条导出**
- **Given** HR 准备了合法的 `employees.csv`（含工号、姓名、部门、基本工资、入职日期）、`bonus_rules.csv`（含部门、绩效等级、奖金比例）和 `attendance.csv`（含工号、出勤天数、请假天数）
- **When** 运行薪资批量处理工具
- **Then** 生成 `payroll_YYYY_MM.csv`，每行包含：姓名、应发工资、个税、实发工资，金额使用精确小数（不因浮点误差偏差），且每位员工的实发工资 = 应发工资 - 个税

### Sad Paths

**AC-S1：员工部门字段为空时，工具给出明确错误提示，而非崩溃**
- **Given** `employees.csv` 中某员工的"部门"字段为空
- **When** 工具尝试用部门名称匹配奖金规则
- **Then** 工具不抛出 `NullPointerException`，而是在错误报告中标记该员工行号和工号，提示"部门字段缺失，跳过该员工"，其余合法员工正常处理

**AC-S2：CSV 未配置 header 时，按列名访问给出明确错误**
- **Given** 输入的 `employees.csv` 缺少 header 行（首行直接是数据）
- **When** 工具尝试通过列名（如"基本工资"）读取字段
- **Then** 工具不抛出 `IllegalStateException` 并中断，而是提示"CSV 文件缺少 header 行，请检查文件格式"，并终止处理并退出，不生成任何不完整的输出文件

**AC-S3：CSV 中出现重复列名时，工具警告用户**
- **Given** `employees.csv` 中存在两列均命名为"备注"
- **When** 工具解析该文件
- **Then** 工具提示"检测到重复列名：备注，可能导致数据读取不完整"，并记录受影响的列信息，不静默丢失数据

**AC-S4：工资金额字段包含非数字内容时，给出行级错误**
- **Given** `employees.csv` 中某行的"基本工资"字段值为"N/A"或空字符串
- **When** 工具尝试解析该字段为数值
- **Then** 工具不抛出 `NumberFormatException` 并崩溃，而是在错误报告中标记该行号和工号，提示"基本工资字段格式无效"，其余合法行正常处理

**AC-S5：输入文件不存在时，给出清晰的文件缺失提示**
- **Given** 工具启动时指定的 `employees.csv` 路径不存在
- **When** 工具尝试读取该文件
- **Then** 工具输出"输入文件未找到：{文件路径}，请确认文件路径后重试"，不生成任何输出文件，退出码非 0

## 技术要求

- 语言：Java 17+，构建工具：Maven
- 核心库：Apache Commons CSV 1.14.1（`CSVParser`、`CSVPrinter`、`CSVFormat`）
- 测试框架：JUnit 5 + AssertJ
- 金额计算使用 `BigDecimal`（避免浮点误差）
- 个税算法：使用中国大陆 2019 年个税起征点 5000 元 + 7 档税率表
- tasks.md 中每个任务对应一个 TDD 循环（RED → GREEN → REFACTOR），并注明对应的验收标准编号（AC-H1、AC-S1 等）
```

### 🎯 预期输出

运行后，OpenSpec 将在 `openspec/changes/payroll-csv-processor-payroll-calculation/` 目录下生成：

```
openspec/changes/payroll-csv-processor-payroll-calculation/
├── .openspec.yaml          ← 变更元数据
├── proposal.md             ← 是什么、为什么、范围边界
├── specs/
│   └── payroll-calculation.spec.md  ← 6 个验收标准（BDD 格式）
├── design.md               ← 技术方案（含 CSVParser/CSVPrinter 用法）
└── tasks.md                ← TDD 任务清单（每条对应一个 AC）
```

---

## 四、第二步：`/openspec-apply` —— TDD 实现任务

### 📋 提示词（可直接复制粘贴）

```
/openspec-apply payroll-csv-processor-payroll-calculation

请按照 tasks.md 中的任务清单，使用 TDD red-green-refactor 方法逐一实现。具体要求：

1. **每个任务的执行顺序**：
   - 🔴 RED：先在 `src/test/java` 下编写一个**失败的**接口测试（JUnit 5），测试方法名使用英文 given_when_then 格式，对应验收标准编号（如 `given_validEmployeeCsvFiles_when_runPayrollProcessor_then_generatePayrollCsvWithCorrectNetSalary`）
   - 🟢 GREEN：在 `src/main/java` 下编写**最小实现代码**，仅让该测试通过，不过度设计
   - 🔵 REFACTOR：在保持测试通过的前提下，对生产代码和测试代码做必要重构（消除重复、改善命名、提取方法等）
   - ✅ 标记任务完成：将 tasks.md 中该任务的 `- [ ]` 改为 `- [x]`

2. **测试类结构要求**：
   - Happy Path 测试类：`PayrollProcessorHappyPathTest.java`
   - Sad Path 测试类：`PayrollProcessorSadPathTest.java`
   - 每个测试方法只测试一个验收标准
   - 使用 AssertJ 的 `assertThat()` 进行断言

3. **commons-csv 使用要求**：
   - 读取 CSV：使用 `CSVFormat.DEFAULT.withFirstRecordAsHeader().parse(reader)` 或 `CSVFormat.Builder` API
   - 写入 CSV：使用 `CSVPrinter`
   - 错误处理：捕获 `IllegalStateException`（无 header）等，不让异常传播到上层

4. **每完成一个任务后，运行以下命令验证**：
   ```
   mvn test "-Drat.skip=true"
   ```
   确认所有已完成的测试通过后，再进入下一个任务。

5. 如果实现过程中发现设计文档（design.md）需要调整，请先告知我，再更新文档，不要悄悄修改。
```

### 🎯 预期过程（任务执行示例）

```
## Implementing: payroll-csv-processor-payroll-calculation (schema: spec-driven)

Working on task 1/7: AC-H1 - 实现正常薪资计算与工资条导出（RED）
  ✓ 创建 PayrollProcessorHappyPathTest.java
  ✓ 编写失败测试：given_validCsvFiles_when_process_then_generatePayrollCsv
  ✓ 运行 mvn test → 1 test FAILED（RED 状态确认）

Working on task 1/7: AC-H1 - 实现正常薪资计算与工资条导出（GREEN）
  ✓ 创建 PayrollProcessor.java、CsvReader.java、TaxCalculator.java
  ✓ 最小实现代码
  ✓ 运行 mvn test → 1 test PASSED（GREEN 状态确认）

Working on task 1/7: AC-H1 - 重构（REFACTOR）
  ✓ 提取 BigDecimal 计算方法
  ✓ 运行 mvn test → 1 test PASSED（REFACTOR 完成）
  ✓ Task 1 complete → tasks.md 标记 [x]
```

---

## 五、第三步：`/openspec-archive` —— 归档变更

### 📋 提示词（可直接复制粘贴）

```
/openspec-archive payroll-csv-processor-payroll-calculation

所有任务已完成，请归档此变更。归档前请：

1. 检查 tasks.md 中是否所有任务都已标记为 `- [x]`，如有未完成项，请先告知我
2. 如果 `openspec/changes/payroll-csv-processor-payroll-calculation/specs/` 下有 delta specs，请将其同步到主规格 `openspec/specs/payroll-calculation/spec.md`
3. 归档完成后，告知我归档路径（格式：`openspec/changes/archive/YYYY-MM-DD-payroll-csv-processor-payroll-calculation/`）
```

### 🎯 预期输出

```
## Archive Complete

**Change:** payroll-csv-processor-payroll-calculation
**Schema:** spec-driven
**Archived to:** openspec/changes/archive/2026-XX-XX-payroll-csv-processor-payroll-calculation/
**Specs:** ✓ Synced to openspec/specs/payroll-calculation/spec.md

All artifacts complete. All tasks complete. ✓
```

---

## 六、完整工作流时序图

```
┌──────────────────────────────────────────────────────────────────────┐
│         使用 OpenSpec 在 Copilot CLI 中 TDD 开发用户故事              │
└──────────────────────────────────────────────────────────────────────┘

你（HR）          Copilot CLI               代码库文件
  │                   │                          │
  │ /openspec-propose │                          │
  │──────────────────▶│                          │
  │                   │ openspec new change       │
  │                   │──────────────────────────▶│ .openspec.yaml
  │                   │ openspec instructions     │
  │                   │◀─────────────────────────│
  │                   │ 生成 proposal.md          │
  │                   │──────────────────────────▶│ proposal.md
  │                   │ 生成 specs/               │
  │                   │──────────────────────────▶│ specs/payroll-calculation.spec.md
  │                   │ 生成 design.md            │
  │                   │──────────────────────────▶│ design.md
  │                   │ 生成 tasks.md             │
  │                   │──────────────────────────▶│ tasks.md
  │◀──────────────────│ "Ready for implementation!│
  │                   │  Run /opsx:apply"         │
  │                   │                          │
  │ /openspec-apply   │                          │
  │──────────────────▶│                          │
  │                   │ [Task 1 - AC-H1]          │
  │                   │ 🔴 写失败测试             │
  │                   │──────────────────────────▶│ PayrollProcessorHappyPathTest.java
  │                   │ mvn test → FAILED ✓       │
  │                   │ 🟢 写最小实现代码          │
  │                   │──────────────────────────▶│ PayrollProcessor.java 等
  │                   │ mvn test → PASSED ✓       │
  │                   │ 🔵 重构                   │
  │                   │ mvn test → PASSED ✓       │
  │                   │ ✅ tasks.md: [ ]→[x]      │
  │                   │                          │
  │                   │ [Task 2 - AC-S1] ...      │
  │                   │ [Task 3 - AC-S2] ...      │
  │                   │ [Task 4 - AC-S3] ...      │
  │                   │ [Task 5 - AC-S4] ...      │
  │                   │ [Task 6 - AC-S5] ...      │
  │◀──────────────────│ "All tasks complete!      │
  │                   │  Ready to archive."       │
  │                   │                          │
  │ /openspec-archive │                          │
  │──────────────────▶│                          │
  │                   │ 检查完成度                │
  │                   │ 同步 delta specs          │
  │                   │──────────────────────────▶│ openspec/specs/payroll-calculation/
  │                   │ mv changes/ archive/      │
  │◀──────────────────│ "Archive Complete ✓"      │
```

---

## 七、关键技术说明：commons-csv 在 6 个 AC 中的作用

```
┌─────────────────────────────────────────────────────────────────────┐
│              commons-csv API 与验收标准对照表                        │
├──────────┬──────────────────────────────┬──────────────────────────┤
│  AC 编号 │  触发场景                     │  commons-csv 关键点       │
├──────────┼──────────────────────────────┼──────────────────────────┤
│  AC-H1   │ 正常读取 3 个 CSV，输出结果   │ CSVParser + CSVPrinter    │
│          │                              │ withFirstRecordAsHeader() │
│          │                              │ BigDecimal 精确计算       │
├──────────┼──────────────────────────────┼──────────────────────────┤
│  AC-S1   │ 部门字段为空                  │ record.get("部门")返回""  │
│          │                              │ 需判断 isBlank()          │
├──────────┼──────────────────────────────┼──────────────────────────┤
│  AC-S2   │ 缺少 header 行               │ 不使用 withFirstRecord-   │
│          │                              │ AsHeader() 时抛出         │
│          │                              │ IllegalStateException     │
├──────────┼──────────────────────────────┼──────────────────────────┤
│  AC-S3   │ 重复列名"备注"               │ CSVFormat 检测重复 header │
│          │                              │ 可用 getDuplicateHeaders()│
├──────────┼──────────────────────────────┼──────────────────────────┤
│  AC-S4   │ 基本工资字段为"N/A"或空      │ record.get("基本工资")    │
│          │                              │ 需 try-catch             │
│          │                              │ NumberFormatException     │
├──────────┼──────────────────────────────┼──────────────────────────┤
│  AC-S5   │ employees.csv 不存在         │ new FileReader() 抛出     │
│          │                              │ FileNotFoundException     │
│          │                              │ 检查退出码非 0            │
└──────────┴──────────────────────────────┴──────────────────────────┘
```

---

## 八、常见问题与注意事项

### Q1：`/openspec-propose` 时需要提供变更名称吗？

是的，建议提供 kebab-case 格式的名称（如 `payroll-csv-processor-payroll-calculation`），否则 AI 会根据描述自动推导，可能不够精确。

### Q2：`/openspec-apply` 执行中途被打断了怎么办？

直接再次运行 `/openspec-apply payroll-csv-processor-payroll-calculation`，AI 会自动读取 tasks.md 中的进度（已完成的 `[x]`），从未完成的任务继续。

### Q3：实现过程中发现 design.md 的方案不对，该怎么办？

在 apply 阶段随时告诉 AI"这个设计需要调整"，AI 会暂停（`## Implementation Paused`），帮你更新 design.md，再继续实现。OpenSpec 强调"流动，不死板"，不存在"不能回头改规格"的阶段锁定。

### Q4：运行测试的命令是什么？

```bash
mvn test "-Drat.skip=true"
```

（必须加 `-Drat.skip=true` 跳过 Apache RAT 许可证检查，否则新增的 Java 文件会因缺少 Apache 许可证头而导致构建失败。）

### Q5：`/openspec-archive` 后，如果需要继续迭代（比如加新的 sad path），怎么做？

归档完成后，用新的变更名重新开始：
```
/openspec-propose payroll-csv-processor-payroll-calculation-v2
```

---

## 九、快速参考卡（可截图保存）

```
╔═════════════════════════════════════════════════════════════════╗
║           OpenSpec × TDD 快速参考卡                              ║
╠═════════════════════════════════════════════════════════════════╣
║                                                                  ║
║  步骤 1 ─ 规格设计                                               ║
║  ┌─────────────────────────────────────────────────────────┐   ║
║  │ /openspec-propose payroll-csv-processor-payroll-        │   ║
║  │ calculation                                             │   ║
║  │ [粘贴上方完整的用户故事 + 6 个 AC 描述]                  │   ║
║  └─────────────────────────────────────────────────────────┘   ║
║                                                                  ║
║  步骤 2 ─ TDD 实现                                               ║
║  ┌─────────────────────────────────────────────────────────┐   ║
║  │ /openspec-apply payroll-csv-processor-payroll-          │   ║
║  │ calculation                                             │   ║
║  │ [粘贴上方完整的 TDD 要求描述]                            │   ║
║  └─────────────────────────────────────────────────────────┘   ║
║                                                                  ║
║  步骤 3 ─ 归档                                                   ║
║  ┌─────────────────────────────────────────────────────────┐   ║
║  │ /openspec-archive payroll-csv-processor-payroll-        │   ║
║  │ calculation                                             │   ║
║  │ [粘贴上方完整的归档要求描述]                             │   ║
║  └─────────────────────────────────────────────────────────┘   ║
║                                                                  ║
║  测试命令：mvn test "-Drat.skip=true"                            ║
╚═════════════════════════════════════════════════════════════════╝
```

---

## 十、参考资源

- [OpenSpec GitHub 仓库](https://github.com/Fission-AI/OpenSpec) — 官方文档与最新版本
- [OpenSpec OPSX 工作流文档](https://github.com/Fission-AI/OpenSpec/blob/main/docs/opsx.md) — 详细命令说明
- [Apache Commons CSV 1.14.1 Javadoc](https://commons.apache.org/proper/commons-csv/apidocs) — CSVParser/CSVPrinter API 参考
- [JUnit 5 用户指南](https://junit.org/junit5/docs/current/user-guide/) — 测试框架参考
- [AssertJ 文档](https://assertj.github.io/doc/) — 断言库参考
- `wubin28/commons-csv` 代码库 — 本练习的代码基础
