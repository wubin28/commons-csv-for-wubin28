## Context

本工具是一个命令行 Java（Maven）应用，基于 Apache Commons CSV 库，面向 HR 专员和薪资计算人员。现有流程依赖手工 Excel，本工具通过读取三个标准 CSV 文件（员工信息、奖金规则、出勤记录），自动完成薪资批量计算并导出结果 CSV，无需财务系统直连。项目已有 commons-csv 依赖；开发方法为 TDD（红-绿-重构）。

## Goals / Non-Goals

**Goals:**
- 从 `employees.csv`、`bonus_rules.csv`、`attendance.csv` 解析输入数据
- 使用 `BigDecimal` 进行精确的应发工资（基本工资 + 奖金）、个税（中国阶梯税率）、实发工资计算
- 输出 `payroll_YYYY_MM.csv`（员工工资条）和 `department_summary_YYYY_MM.csv`（部门汇总）
- 对所有异常场景（文件缺失、缺 header、重复列名、字段为空/非数字）输出行级错误报告，不崩溃
- 全程 TDD，每个 AC 对应独立红-绿-重构循环

**Non-Goals:**
- 不提供 Web UI 或 REST API
- 不直接连接财务系统或银行代发系统
- 不支持 Excel（.xlsx）格式，仅处理 CSV
- 不实现多线程并发处理

## Decisions

### D1：使用 BigDecimal 进行所有金额计算
- **决策**：所有薪资金额（基本工资、奖金、个税、实发工资）使用 `BigDecimal`，舍入模式 `HALF_UP`，保留 2 位小数
- **备选方案**：`double` / `float`——会引入浮点误差，不符合 AC-H1 要求
- **理由**：财务计算必须精确，`BigDecimal` 是 Java 处理货币的标准做法

### D2：错误报告而非异常终止
- **决策**：逐行验证时，对无效行记录错误（行号 + 工号 + 错误描述）并跳过，合法行继续处理；仅在文件级错误（文件不存在、缺少 header）时终止整个处理并退出码非 0
- **备选方案**：遇到第一个错误即抛异常终止——用户体验差，无法一次获得全部错误
- **理由**：行级错误不应阻止合法数据处理（AC-S1、AC-S4）；文件级错误则无法进行任何处理（AC-S2、AC-S5）

### D3：职责分离（独立类）
- **决策**：提取 `TaxCalculator`（个税计算）、`BonusCalculator`（奖金计算）、`CsvInputValidator`（输入校验）、`DepartmentSummaryExporter`（部门汇总导出）为独立类
- **理由**：单一职责，便于单独测试和重构（REFACTOR 阶段目标）

### D4：CSVFormat 配置
- **决策**：使用 `CSVFormat.DEFAULT.withFirstRecordAsHeader().withIgnoreEmptyLines(true)` 解析；在校验阶段主动检测 header 缺失（文件第一行不含预期列名时报错）
- **理由**：commons-csv 的 `withFirstRecordAsHeader()` 在无 header 时会将第一行数据当作 header，需要在业务层主动校验预期列名是否存在

## Risks / Trade-offs

- **[风险] 文件编码**：输入 CSV 可能是 GBK（中文 Windows 默认）而非 UTF-8 → **缓解**：读取时指定 `Charset`，默认 UTF-8，可通过参数配置
- **[风险] 个税规则变化**：中国个税阶梯税率可能调整 → **缓解**：将税率表提取为常量或配置，便于更新
- **[取舍] 行级跳过 vs 全量校验**：跳过无效行可能导致输出不完整 → 接受，因为输出文件中已有行级错误报告，财务人员可核查
