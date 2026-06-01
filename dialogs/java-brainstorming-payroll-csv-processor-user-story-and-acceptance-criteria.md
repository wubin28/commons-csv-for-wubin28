# 用户故事：企业员工薪资批量处理工具

## 用户故事

**作为**薪资管理员，
**我想**通过上传员工信息、奖金规则和出勤数据的 CSV 文件来批量处理全体员工的薪资，
**以便**自动生成准确的工资条和部门汇总报表，供财务系统导入和银行代发使用。

---

## 背景说明

本工具以 [Apache Commons CSV](https://commons.apache.org/proper/commons-csv/) 作为 CSV 读写桥梁，连接"人工 Excel/CSV 流程"与"Java 自动化计算逻辑"。

**输入文件：**

| 文件 | 来源系统 | 关键字段 |
|------|----------|----------|
| `employees.csv` | HR 系统 | 工号、姓名、部门、基本工资、入职日期 |
| `bonus_rules.csv` | 管理层配置 | 部门、绩效等级、奖金比例 |
| `attendance.csv` | 考勤系统 | 工号、出勤天数、请假天数 |

**输出文件：**

| 文件 | 目标系统 | 关键字段 |
|------|----------|----------|
| `payroll_YYYY_MM.csv` | 银行代发 / 员工确认 | 姓名、应发工资、个税、实发工资 |
| `dept_summary.csv` | 财务系统 | 部门、人数、工资总额 |

---

## 验收条件（BDD 风格）

### Happy Path 场景

---

#### HP-1：标准端到端薪资批量处理

```
Given 准备了格式正确的三份输入文件：
      - employees.csv（含工号、姓名、部门、基本工资）
      - bonus_rules.csv（含部门、绩效等级、奖金比例）
      - attendance.csv（含工号、出勤天数）
      所有文件均通过 CSVFormat 正确配置了表头

When  薪资管理员运行批量处理工具，指定当前处理月份（如 2026-05）

Then  工具生成 payroll_2026_05.csv，包含每位员工的姓名、应发工资、个税、实发工资
And   工具生成 dept_summary.csv，包含每个部门的人数和工资总额
And   两份输出文件均可被财务系统直接导入（字段顺序、编码格式符合约定）
And   工具输出处理摘要（处理员工数、生成工资条数、跳过记录数）
```

---

#### HP-2：分段累进个税精度验证

```
Given employees.csv 中有三位员工，月应税收入分别为：
      - 员工A：3,000 元（适用 3% 税率档）
      - 员工B：8,000 元（适用 10% 税率档）
      - 员工C：25,000 元（适用 20% 税率档）

When  工具按国家累进税率规则计算各员工个税

Then  员工A 个税 = 90.00 元
And   员工B 个税 = 590.00 元（前 3,000 元按 3%，超出部分按 10%）
And   员工C 个税 = 3,290.00 元（分段累计计算）
And   所有金额精确到分，与手工计算结果完全一致，无浮点精度偏差
```

---

#### HP-3：部门奖金规则匹配计算

```
Given bonus_rules.csv 配置如下：
      - 技术部 / 绩效A级 → 奖金比例 20%
      - 销售部 / 绩效B级 → 奖金比例 10%
And   employees.csv 中：
      - 张三（技术部，绩效A级，基本工资 10,000 元）
      - 李四（销售部，绩效B级，基本工资 8,000 元）

When  工具匹配员工与奖金规则并计算奖金

Then  张三的奖金 = 2,000.00 元（10,000 × 20%）
And   李四的奖金 = 800.00 元（8,000 × 10%）
And   payroll_YYYY_MM.csv 中的应发工资 = 基本工资 + 奖金（加班费等其他项目不计入本场景）
```

---

#### HP-4：出勤天数不足时的工资按比例扣款

```
Given attendance.csv 中王五本月记录为：
      - 标准工作日：22 天
      - 实际出勤：20 天（请假 2 天，事假不带薪）
And   王五基本工资为 6,600 元

When  工具处理出勤数据并计算实际应发基本工资

Then  王五基本工资部分 = 6,600 × (20 ÷ 22) = 6,000.00 元（精确到分）
And   奖金部分仍按完整月份的基本工资比例计算（具体规则以 bonus_rules.csv 配置为准）
And   工资条中备注栏注明"出勤 20/22 天"
```

---

### Sad Path 场景

---

#### SP-1：员工部门字段为空时防止 NullPointerException

```
Given employees.csv 中存在一条记录，部门字段为空（空字符串或缺失）
And   工具需要用部门名称在 bonus_rules.csv 中查找奖金规则

When  工具处理到该员工记录

Then  工具不抛出 NullPointerException
And   该员工的奖金计为 0（无法匹配规则，保守处理）
And   工具输出警告日志："员工[工号]部门字段为空，已跳过奖金计算，请核实数据"
And   工具继续处理其余员工，不中断整批次任务
And   最终工资条中该员工条目仍存在，应发工资 = 基本工资（含出勤调整，不含奖金）
```

---

#### SP-2：CSV 未配置表头却按列名访问字段

```
Given 工具尝试读取一个未通过 CSVFormat.withHeader() 配置表头的 CSV 文件
And   代码中使用 record.get("工资") 按列名方式访问字段

When  工具解析该文件并访问字段

Then  工具捕获底层 IllegalStateException 并转换为用户可理解的配置错误
And   错误信息为："CSV 格式配置错误：未启用表头映射，请在 CSVFormat 中调用 withHeader() 方法"
And   工具终止当前文件的处理并报告错误，不静默产生空值或错误数据
And   其他已正确配置的文件不受影响（如果是多文件处理模式）
```

---

#### SP-3：CSV 文件存在重复列名导致数据丢失

```
Given employees.csv 中存在两列均命名为"备注"（如附加说明和绩效备注均使用了相同列名）

When  工具使用 commons-csv 解析该文件

Then  工具检测到重复列名并拒绝处理该文件
And   错误信息为："CSV 文件解析失败：存在重复列名 '备注'，请修正文件后重新上传"
And   工具不静默地只读取最后一列的值（即不产生错误数据）
And   工具提示薪资管理员检查源文件并重新导出
```

---

#### SP-4：大额薪资奖金计算中的浮点精度丢失

```
Given employees.csv 中某员工基本工资为 99,999 元
And   该员工所在部门奖金比例为 15%（bonus_rules.csv 配置）

When  工具计算该员工的奖金

Then  奖金精确为 14,999.85 元（而非因 double 运算截断或舍入为 14,999.00 或 15,000.00 元）
And   应发工资 = 99,999.00 + 14,999.85 = 114,998.85 元，精确到分
And   dept_summary.csv 中该部门的工资总额累加同样使用精确算术，无累积误差
```

---

#### SP-5：出勤 CSV 中存在员工名单以外的工号

```
Given attendance.csv 中包含工号 "EMP-9999" 的出勤记录
And   employees.csv 中不存在工号 "EMP-9999" 的员工

When  工具匹配出勤记录与员工信息

Then  工具跳过工号 "EMP-9999" 的出勤记录，不将其纳入薪资计算
And   工具输出警告日志："出勤记录中工号 EMP-9999 在员工名单中不存在，已忽略"
And   工具继续处理其余可匹配的员工记录，不中断整批次任务
And   最终处理摘要中注明跳过的不匹配记录数量，供薪资管理员核查
```

---

## 场景覆盖矩阵

| AC 编号 | 场景类型 | 覆盖的 Java 常见 Bug / 风险 | 涉及的 commons-csv 功能 |
|---------|----------|-----------------------------|-------------------------|
| HP-1 | Happy Path | — | CSVParser 读取、CSVPrinter 写出、CSVFormat.withHeader() |
| HP-2 | Happy Path | double 精度丢失（BigDecimal 验证） | CSVParser 数值字段读取 |
| HP-3 | Happy Path | — | CSVParser 多文件关联读取 |
| HP-4 | Happy Path | 整数除法截断 | CSVParser 数值字段读取 |
| SP-1 | Sad Path | NullPointerException | CSVRecord.get() 空值处理 |
| SP-2 | Sad Path | IllegalStateException | CSVFormat 表头配置缺失 |
| SP-3 | Sad Path | 重复列名静默数据丢失 | CSVFormat.DuplicateHeaderMode |
| SP-4 | Sad Path | double 精度累积误差 | CSVPrinter 精确数值输出 |
| SP-5 | Sad Path | 数据关联错误（跨文件孤儿记录） | CSVParser 多文件处理 |
