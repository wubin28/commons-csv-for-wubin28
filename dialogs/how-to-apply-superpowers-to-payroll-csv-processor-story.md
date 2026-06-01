# 如何使用 Superpowers 技能开发 payroll-csv-processor

> **写作日期**：2026-06-01  
> **适用环境**：GitHub Copilot CLI + Claude Sonnet 4.6 + Superpowers（已安装 `superpowers@superpowers-marketplace`）  
> **目标代码库**：`wubin28/commons-csv`（kata 练习仓库）

---

## 一、背景：Superpowers 是什么？

[Superpowers](https://github.com/obra/superpowers) 是由 Jesse Vincent（[Prime Radiant](https://primeradiant.com/)）打造的**代码代理方法论框架**，通过"技能（skill）"的方式将最佳工程实践注入 AI 代码助手（GitHub Copilot CLI、Claude Code、Cursor 等）。

其核心工作流为：

```
brainstorming → writing-plans → subagent-driven-development
                                    ↓ 每个任务
                           test-driven-development
                                    ↓ 完成时
                    verification-before-completion
```

### 与 GitHub Copilot CLI 的集成

在 GitHub Copilot CLI 中安装 Superpowers 后（命令见官方 README），技能以 `/superpowers:<技能名>` 的方式调用。例如：

```
/superpowers:test-driven-development <提示词>
/superpowers:verification-before-completion <提示词>
```

---

## 二、两个核心技能说明

### 2.1 `test-driven-development`

**触发时机**：实现任何功能或修复任何 Bug **之前**，不得有例外。

**铁律**：`NO PRODUCTION CODE WITHOUT A FAILING TEST FIRST`
- 没有先看到测试失败，就不知道测试是否在测正确的东西。
- 先写了代码再补测试？删掉重来。
- "保留作参考"也不行。删掉就是删掉。

**Red-Green-Refactor 循环**：

```
RED   → 写一个最小的失败测试，确认它因"功能缺失"而失败（不是语法错误）
GREEN → 写最简单的生产代码让测试通过（不过度设计，YAGNI）
REFACTOR → 在测试保持绿色的前提下清理代码（去重、改名、提取辅助方法）
```

### 2.2 `verification-before-completion`

**触发时机**：在宣布工作"完成"、提交（commit）或创建 PR **之前**。

**铁律**：`NO COMPLETION CLAIMS WITHOUT FRESH VERIFICATION EVIDENCE`
- 没有在**当前这条消息中**运行验证命令，就不能宣称通过。
- "应该能过"≠ 过。"之前跑过了"≠ 现在过。

**验证门控流程**：
```
1. 确定：哪条命令能证明这个声明？
2. 运行：完整执行该命令（新鲜运行，不走缓存）
3. 读取：看完整输出，检查退出码，数失败个数
4. 核实：输出能证实声明吗？
   - 能 → 带证据陈述结论
   - 不能 → 陈述真实状态（带证据）
5. 只有第 4 步通过，才能做出声明
```

---

## 三、用户故事与验收条件

### 用户故事：企业员工薪资批量处理工具

**作为**薪资管理员，  
**我想**通过上传员工信息、奖金规则和出勤数据的 CSV 文件来批量处理全体员工的薪资，  
**以便**自动生成准确的工资条和部门汇总报表，供财务系统导入和银行代发使用。

### 输入文件

| 文件 | 来源系统 | 关键字段 |
|------|----------|----------|
| `employees.csv` | HR 系统 | 工号、姓名、部门、基本工资、入职日期 |
| `bonus_rules.csv` | 管理层配置 | 部门、绩效等级、奖金比例 |
| `attendance.csv` | 考勤系统 | 工号、出勤天数、请假天数 |

### 输出文件

| 文件 | 目标系统 | 关键字段 |
|------|----------|----------|
| `payroll_YYYY_MM.csv` | 银行代发 / 员工确认 | 姓名、应发工资、个税、实发工资 |
| `dept_summary.csv` | 财务系统 | 部门、人数、工资总额 |

### 验收场景（BDD 风格）

#### HP-1：标准端到端薪资批量处理

```gherkin
Given 准备了格式正确的三份输入文件：
  - employees.csv（含工号、姓名、部门、基本工资）
  - bonus_rules.csv（含部门、绩效等级、奖金比例）
  - attendance.csv（含工号、出勤天数）
  所有文件均通过 CSVFormat 正确配置了表头

When 薪资管理员运行批量处理工具，指定当前处理月份（如 2026-05）

Then 工具生成 payroll_2026_05.csv，包含每位员工的姓名、应发工资、个税、实发工资
And  工具生成 dept_summary.csv，包含每个部门的人数和工资总额
And  两份输出文件均可被财务系统直接导入（字段顺序、编码格式符合约定）
And  工具输出处理摘要（处理员工数、生成工资条数、跳过记录数）
```

#### SP-1：员工部门字段为空时防止 NullPointerException

```gherkin
Given employees.csv 中存在一条记录，部门字段为空（空字符串或缺失）
And  工具需要用部门名称在 bonus_rules.csv 中查找奖金规则

When 工具处理到该员工记录

Then 工具不抛出 NullPointerException
And  该员工的奖金计为 0（无法匹配规则，保守处理）
And  工具输出警告日志："员工[工号]部门字段为空，已跳过奖金计算，请核实数据"
And  工具继续处理其余员工，不中断整批次任务
And  最终工资条中该员工条目仍存在，应发工资 = 基本工资（含出勤调整，不含奖金）
```

#### SP-2：CSV 未配置表头却按列名访问字段

```gherkin
Given 工具尝试读取一个未通过 CSVFormat.withHeader() 配置表头的 CSV 文件
And  代码中使用 record.get("工资") 按列名方式访问字段

When 工具解析该文件并访问字段

Then 工具捕获底层 IllegalStateException 并转换为用户可理解的配置错误
And  错误信息为："CSV 格式配置错误：未启用表头映射，请在 CSVFormat 中调用 withHeader() 方法"
And  工具终止当前文件的处理并报告错误，不静默产生空值或错误数据
And  其他已正确配置的文件不受影响（如果是多文件处理模式）
```

#### SP-3：CSV 文件存在重复列名导致数据丢失

```gherkin
Given employees.csv 中存在两列均命名为"备注"

When 工具使用 commons-csv 解析该文件

Then 工具检测到重复列名并拒绝处理该文件
And  错误信息为："CSV 文件解析失败：存在重复列名 '备注'，请修正文件后重新上传"
And  工具不静默地只读取最后一列的值（即不产生错误数据）
And  工具提示薪资管理员检查源文件并重新导出
```

#### SP-4：大额薪资奖金计算中的浮点精度丢失

```gherkin
Given employees.csv 中某员工基本工资为 99,999 元
And  该员工所在部门奖金比例为 15%（bonus_rules.csv 配置）

When 工具计算该员工的奖金

Then 奖金精确为 14,999.85 元（而非因 double 运算截断或舍入为 14,999.00 或 15,000.00 元）
And  应发工资 = 99,999.00 + 14,999.85 = 114,998.85 元，精确到分
And  dept_summary.csv 中该部门的工资总额累加同样使用精确算术，无累积误差
```

#### SP-5：出勤 CSV 中存在员工名单以外的工号

```gherkin
Given attendance.csv 中包含工号 "EMP-9999" 的出勤记录
And  employees.csv 中不存在工号 "EMP-9999" 的员工

When 工具匹配出勤记录与员工信息

Then 工具跳过工号 "EMP-9999" 的出勤记录，不将其纳入薪资计算
And  工具输出警告日志："出勤记录中工号 EMP-9999 在员工名单中不存在，已忽略"
And  工具继续处理其余可匹配的员工记录，不中断整批次任务
And  最终处理摘要中注明跳过的不匹配记录数量，供薪资管理员核查
```

---

## 四、`/superpowers:test-driven-development` 提示词

> **用法**：在 GitHub Copilot CLI 中输入 `/superpowers:test-driven-development`，然后粘贴下方提示词（或在同一行空格后粘贴）。

---

```
我们正在 wubin28/commons-csv kata 仓库（位于 C:\Users\wubin\OOR\katas\commons-csv）中，
开发一个名为 payroll-csv-processor 的独立 Java 应用。
请严格遵循 Red-Green-Refactor 的 TDD 方法来实现。

═══════════════════════════════════════════
项目结构要求
═══════════════════════════════════════════

1. 在仓库根目录下创建新目录 payroll-csv-processor/，作为独立 Maven 项目。
2. 目录结构：
   payroll-csv-processor/
   ├── pom.xml
   └── src/
       ├── main/java/com/example/payroll/
       │   ├── PayrollProcessor.java       （主业务逻辑）
       │   ├── model/Employee.java         （员工数据模型）
       │   ├── model/BonusRule.java        （奖金规则模型）
       │   ├── model/AttendanceRecord.java （出勤记录模型）
       │   ├── model/PayrollRecord.java    （工资条模型）
       │   └── model/ProcessingSummary.java（处理摘要）
       └── test/java/com/example/payroll/
           └── PayrollProcessorTest.java   （所有测试）

3. pom.xml 关键依赖（Java 11，JUnit Jupiter 5.x）：
   - org.apache.commons:commons-csv:1.14.1
   - org.junit.jupiter:junit-jupiter:5.10.2（scope=test）
   - Maven Surefire Plugin 配置以支持 JUnit 5

═══════════════════════════════════════════
用户故事
═══════════════════════════════════════════

作为薪资管理员，我想通过上传三份 CSV 文件（employees.csv、bonus_rules.csv、
attendance.csv）批量处理薪资，以便生成 payroll_YYYY_MM.csv 和 dept_summary.csv。

═══════════════════════════════════════════
TDD 实现顺序（严格按照 Red-Green-Refactor）
═══════════════════════════════════════════

按以下顺序实现 6 个测试场景，每个场景必须经历完整的 Red→Green→Refactor 循环。
铁律：在看到测试失败（RED）之前，绝对不得编写生产代码。

──────────────────────────────────────────
场景 1（HP-1）：标准端到端薪资批量处理
──────────────────────────────────────────
测试方法名：processPayroll_withValidInputFiles_generatesPayrollAndSummaryFiles

Given（测试输入数据，使用字符串或临时文件）：
  employees.csv 内容：
    工号,姓名,部门,基本工资,入职日期
    EMP-001,张三,技术部,10000.00,2020-01-01
    EMP-002,李四,销售部,8000.00,2019-06-15

  bonus_rules.csv 内容：
    部门,绩效等级,奖金比例
    技术部,A,20
    销售部,B,10

  attendance.csv 内容：
    工号,出勤天数,标准工作日
    EMP-001,22,22
    EMP-002,22,22

  处理月份：2026-05

When：PayrollProcessor.process(employeesPath, bonusRulesPath, attendancePath, "2026-05", outputDir)

Then（断言）：
  - payroll_2026_05.csv 存在，包含 EMP-001 和 EMP-002 的行
  - dept_summary.csv 存在，包含"技术部"和"销售部"的行
  - 处理摘要（ProcessingSummary）：processedCount=2, generatedCount=2, skippedCount=0
  - 张三应发工资 = 10000 + 2000（奖金20%）= 12000.00（用 BigDecimal 断言，精确到分）
  - 李四应发工资 = 8000 + 800（奖金10%）= 8800.00

技术要求：
  - 所有金额使用 java.math.BigDecimal，禁止使用 double/float
  - 使用 CSVFormat.DEFAULT.builder().setHeader(...).setSkipHeaderRecord(true).get() 读取 CSV
  - 使用 CSVFormat.DEFAULT.builder().setHeader(...).get() 写入 CSV

──────────────────────────────────────────
场景 2（SP-1）：员工部门字段为空时防止 NullPointerException
──────────────────────────────────────────
测试方法名：processPayroll_whenEmployeeDepartmentIsEmpty_skipsBonusWithWarning

Given：
  employees.csv 中 EMP-001 的部门字段为空字符串
  bonus_rules.csv 正常配置

When：正常调用 process()

Then：
  - 不抛出 NullPointerException（assertDoesNotThrow）
  - EMP-001 的奖金为 BigDecimal.ZERO
  - 警告日志包含"员工EMP-001部门字段为空，已跳过奖金计算，请核实数据"
  - ProcessingSummary.skippedBonusCount == 1
  - 工资条中 EMP-001 存在，应发工资 = 基本工资（无奖金）

──────────────────────────────────────────
场景 3（SP-2）：CSV 未配置表头却按列名访问
──────────────────────────────────────────
测试方法名：readCsv_whenHeaderNotConfigured_throwsConfigurationException

Given：
  创建一个用 CSVFormat.DEFAULT（不带 withHeader()）解析的 CSV 文件
  代码尝试调用 record.get("工资") 按列名访问

When：调用 CsvReader.readWithoutHeader(csvContent, "工资")

Then：
  - 抛出自定义的 CsvConfigurationException（包装 IllegalStateException）
  - 异常消息为"CSV 格式配置错误：未启用表头映射，请在 CSVFormat 中调用 withHeader() 方法"
  - 不静默产生 null 或空字符串

──────────────────────────────────────────
场景 4（SP-3）：CSV 存在重复列名
──────────────────────────────────────────
测试方法名：readCsv_whenDuplicateHeaderExists_throwsDuplicateHeaderException

Given：
  CSV 内容有两列都叫"备注"：
    工号,姓名,备注,备注
    EMP-001,张三,绩效备注,附加说明

When：CsvReader.detectDuplicateHeaders(csvContent)

Then：
  - 抛出自定义的 DuplicateHeaderException
  - 异常消息为"CSV 文件解析失败：存在重复列名 '备注'，请修正文件后重新上传"
  - 不静默只读取最后一列的值

──────────────────────────────────────────
场景 5（SP-4）：BigDecimal 精度（大额薪资奖金）
──────────────────────────────────────────
测试方法名：calculateBonus_withLargeSalaryAndFractionalRate_maintainsPrecision

Given：
  基本工资 = new BigDecimal("99999.00")
  奖金比例 = new BigDecimal("15")（表示 15%）

When：BonusCalculator.calculate(baseSalary, bonusRate)

Then：
  - 奖金 = new BigDecimal("14999.85")（精确到分，使用 HALF_UP）
  - 应发工资 = new BigDecimal("114998.85")
  - 断言使用 assertEquals(expected, actual)，不使用 double 比较

──────────────────────────────────────────
场景 6（SP-5）：出勤 CSV 中存在员工名单以外的工号
──────────────────────────────────────────
测试方法名：processPayroll_whenAttendanceHasUnknownEmployeeId_skipsWithWarning

Given：
  attendance.csv 中包含工号 "EMP-9999"
  employees.csv 中无此工号

When：正常调用 process()

Then：
  - EMP-9999 不出现在 payroll 输出文件中
  - 警告日志包含"出勤记录中工号 EMP-9999 在员工名单中不存在，已忽略"
  - ProcessingSummary.unmatchedAttendanceCount == 1
  - 其余员工正常处理，不中断批次

═══════════════════════════════════════════
构建与测试命令
═══════════════════════════════════════════

从 payroll-csv-processor/ 目录运行：
  mvn test                          # 运行所有测试
  mvn test -Dtest=PayrollProcessorTest               # 运行单个测试类
  mvn test -Dtest=PayrollProcessorTest#<方法名>      # 运行单个测试方法

每完成一个 RED 步骤（测试失败），用上述命令确认测试确实因"功能缺失"而失败，然后再写生产代码。
每完成一个 GREEN 步骤（代码通过），重新运行确认全部测试绿色。

═══════════════════════════════════════════
关键技术约束（必须遵守）
═══════════════════════════════════════════

1. 金额计算：全程使用 BigDecimal，RoundingMode.HALF_UP，scale=2
   禁止：double bonus = salary * 0.15;
   要求：BigDecimal bonus = salary.multiply(rate).divide(HUNDRED, 2, HALF_UP);

2. CSV 读取：使用 Apache Commons CSV（CSVFormat.Builder API，1.9.0+ 风格）
   禁止：CSVFormat.DEFAULT.withHeader(...)（已弃用的 with* 方法）
   要求：CSVFormat.DEFAULT.builder().setHeader(...).setSkipHeaderRecord(true).get()

3. 异常处理：不静默吞掉异常，将底层异常包装为业务异常（含用户可读消息）

4. 测试数据：优先使用字符串内容（new StringReader(csv)），不强依赖文件系统路径

请严格按照 TDD 的 Red-Green-Refactor 循环，从场景 1 开始，逐步实现所有 6 个场景。
实现完成后，告诉我进入 verification-before-completion 阶段。
```

---

## 五、`/superpowers:verification-before-completion` 提示词

> **用法**：完成 TDD 实现后，在 GitHub Copilot CLI 中输入 `/superpowers:verification-before-completion`，然后粘贴下方提示词。

---

```
payroll-csv-processor 的 TDD 实现已声称完成。
请按照 verification-before-completion 的铁律，运行所有验证命令并提供完整证据，
然后才能宣布实现"完成"。

═══════════════════════════════════════════
验证步骤（每步都必须实际运行，不得跳过）
═══════════════════════════════════════════

步骤 1：运行完整测试套件
──────────────────────
命令（在 payroll-csv-processor/ 目录下执行）：
  mvn test

要求：
  - 展示完整命令输出（不截断）
  - 确认最终结果为"BUILD SUCCESS"且失败测试数为 0
  - 如有失败，停止声明完成，先修复

步骤 2：验证全部 6 个场景均有对应测试
──────────────────────────────────────
逐一确认下列测试方法存在且处于"PASSED"状态：

  ✅ HP-1: processPayroll_withValidInputFiles_generatesPayrollAndSummaryFiles
  ✅ SP-1: processPayroll_whenEmployeeDepartmentIsEmpty_skipsBonusWithWarning
  ✅ SP-2: readCsv_whenHeaderNotConfigured_throwsConfigurationException
  ✅ SP-3: readCsv_whenDuplicateHeaderExists_throwsDuplicateHeaderException
  ✅ SP-4: calculateBonus_withLargeSalaryAndFractionalRate_maintainsPrecision
  ✅ SP-5: processPayroll_whenAttendanceHasUnknownEmployeeId_skipsWithWarning

如有任何场景缺失或失败，报告状态（带证据），不得宣布"完成"。

步骤 3：逐一核对验收条件（需求符合度检查）
────────────────────────────────────────────
重新阅读每个场景的 Then 子句，逐条创建 checklist 并逐条勾选：

HP-1：
  [ ] payroll_2026_05.csv 生成且包含所有员工行
  [ ] dept_summary.csv 生成且包含所有部门行
  [ ] ProcessingSummary 中 processedCount/generatedCount/skippedCount 字段正确
  [ ] 金额计算使用 BigDecimal（代码审查确认）

SP-1：
  [ ] 测试用 assertDoesNotThrow 包裹
  [ ] 奖金断言为 BigDecimal.ZERO
  [ ] 警告消息字符串匹配验收条件中的精确措辞

SP-2：
  [ ] 自定义异常类 CsvConfigurationException 存在
  [ ] 异常消息精确匹配："CSV 格式配置错误：未启用表头映射，请在 CSVFormat 中调用 withHeader() 方法"

SP-3：
  [ ] 自定义异常类 DuplicateHeaderException 存在
  [ ] 异常消息精确匹配："CSV 文件解析失败：存在重复列名 '备注'，请修正文件后重新上传"

SP-4：
  [ ] 奖金断言值为 new BigDecimal("14999.85")（不是 14999.85d）
  [ ] 应发工资断言值为 new BigDecimal("114998.85")
  [ ] 测试断言使用 assertEquals 而非 compareTo

SP-5：
  [ ] 断言 EMP-9999 不存在于输出文件中
  [ ] 警告消息精确包含"出勤记录中工号 EMP-9999 在员工名单中不存在，已忽略"
  [ ] ProcessingSummary.unmatchedAttendanceCount == 1

步骤 4：代码质量快速审查
────────────────────────
运行以下检查（从 payroll-csv-processor/ 目录）：
  mvn compile   # 确认无编译警告
  mvn test      # 二次确认（防止步骤 1 以来的状态变化）

确认：
  [ ] 生产代码中无 double/float 用于金额计算
  [ ] CSV 读写均通过 Apache Commons CSV 的 Builder API
  [ ] 无 TODO/FIXME 注释残留在新增代码中
  [ ] 测试类中无测试专用方法污染生产类

步骤 5：TDD 红绿循环验证
────────────────────────
抽查以下 2 个场景，确认红绿循环已执行（查看 git log 或询问实现过程）：
  - SP-4（精度验证）：是否先写了一个用 double 计算导致失败的测试，再改为 BigDecimal？
  - SP-2（异常转换）：是否先写了断言异常类型的测试，再创建 CsvConfigurationException 类？

如无法证明红绿循环已执行，则标记为"TDD 待确认"。

═══════════════════════════════════════════
声明格式（只有在以上所有步骤通过后才能使用）
═══════════════════════════════════════════

"payroll-csv-processor 实现完成。
验证证据：
  - mvn test 输出：[粘贴最后几行，含 BUILD SUCCESS 和 Tests run: 6, Failures: 0, Errors: 0]
  - 全部 6 个测试场景（HP-1 + SP-1~SP-5）均已通过
  - 需求 checklist 全部勾选
  - 无浮点精度问题，无 NPE 风险，CSV API 使用正确"

如有任何步骤未通过，禁止使用上述格式，改为报告实际状态和下一步行动。
```

---

## 六、完整工作流程

```
Step 1: 理解需求
  → 阅读本文档，理解用户故事和 6 个验收场景

Step 2: 调用 TDD 技能
  → 在 Copilot CLI 输入：
    /superpowers:test-driven-development
    [粘贴第四节的提示词]
  → AI 将引导你完成 6 轮 Red-Green-Refactor

Step 3: 完成实现后调用验证技能
  → 在 Copilot CLI 输入：
    /superpowers:verification-before-completion
    [粘贴第五节的提示词]
  → AI 将强制运行验证命令，提供证据后才声明完成

Step 4: 提交代码
  → 验证通过后：git add -A && git commit -m "[payroll] 实现薪资批量处理工具 TDD 全场景"
```

---

## 七、常见问题与注意事项

### Q1：为什么要用 BigDecimal 而不是 double？

`double` 是 IEEE 754 浮点数，无法精确表示所有十进制小数。例如：
```java
System.out.println(99999.0 * 0.15);  // 输出 14999.850000000002，而非 14999.85
```
`BigDecimal` 通过十进制内部存储避免了这个问题：
```java
new BigDecimal("99999").multiply(new BigDecimal("0.15"))
    .setScale(2, RoundingMode.HALF_UP);  // 精确输出 14999.85
```

### Q2：Commons CSV 的 Builder API 和旧 API 的区别？

| 旧 API（已弃用，1.9.0 前）| 新 API（Builder，1.9.0+）|
|--------------------------|--------------------------|
| `CSVFormat.DEFAULT.withHeader("A","B")` | `CSVFormat.DEFAULT.builder().setHeader("A","B").get()` |
| `CSVFormat.DEFAULT.withSkipHeaderRecord(true)` | `CSVFormat.DEFAULT.builder().setSkipHeaderRecord(true).get()` |

### Q3：verification-before-completion 的核心禁止行为

禁止说这些话（在验证命令运行之前）：
- ✗ "应该能通过了"
- ✗ "测试看起来是对的"
- ✗ "之前跑过没问题"
- ✗ "Great！完成了！"

只有在输出了 `BUILD SUCCESS` 和 `Tests run: 6, Failures: 0` 之后，才能说"完成"。

---

## 八、参考资源

- [Superpowers GitHub](https://github.com/obra/superpowers)
- [Superpowers Discord 社区](https://discord.gg/35wsABTejz)
- [Apache Commons CSV 官方文档](https://commons.apache.org/proper/commons-csv/)
- [Apache Commons CSV Javadoc](https://commons.apache.org/proper/commons-csv/apidocs)
- [wubin28/commons-csv kata 仓库](https://github.com/wubin28/commons-csv)
