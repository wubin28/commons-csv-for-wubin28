# 用户故事：企业员工薪资批量处理工具

## 用户故事

**作为** 企业 HR 专员，

**我想** 将 HR 系统导出的员工基础信息（`employees.csv`）、管理层配置的奖金规则（`bonus_rules.csv`）和考勤系统导出的出勤数据（`attendance.csv`）输入到薪资批量处理工具，由工具自动读取三份 CSV、计算每位员工的奖金、个税和实发工资，并生成工资条文件（`payroll_YYYY_MM.csv`）和部门汇总文件（`dept_summary.csv`），

**以便** 我能够高效、准确地完成每月薪资发放工作，将工资条发给员工确认，并将汇总数据提交财务部门做账和银行代发系统。

---

## 业务规则说明

### 输入文件格式

| 文件 | 列名 |
|------|------|
| `employees.csv` | 工号、姓名、部门、基本工资、入职日期 |
| `bonus_rules.csv` | 部门、绩效等级、奖金比例（百分比，如 `20` 表示 20%） |
| `attendance.csv` | 工号、出勤天数、当月应出勤天数 |

### 计算规则

- **出勤工资** = 基本工资 × (实际出勤天数 ÷ 当月应出勤天数)
- **奖金** = 基本工资 × 奖金比例（按员工所在部门 + 绩效等级从 `bonus_rules.csv` 查找）
- **应发工资** = 出勤工资 + 奖金
- **个税**（简化累进税率）：
  - 应发工资 ≤ 5000 元：税率 0%
  - 5001 ～ 8000 元：税率 3%
  - 8001 ～ 17000 元：税率 10%
  - 17001 元以上：税率 20%
- **实发工资** = 应发工资 − 个税
- 所有货币计算须使用 `BigDecimal`，结果保留两位小数（四舍五入）

### 输出文件格式

| 文件 | 列名 |
|------|------|
| `payroll_YYYY_MM.csv` | 工号、姓名、部门、应发工资、个税、实发工资 |
| `dept_summary.csv` | 部门、人数、实发工资总额 |

---

## 验收条件（BDD 风格）

### Happy Path

---

#### AC-HP-1：成功处理单名员工的完整薪资计算

```
Given employees.csv 中有员工"张三"（工号: E001，部门: 研发部，基本工资: 10000）
  And bonus_rules.csv 中研发部 A 级绩效的奖金比例为 20%
  And attendance.csv 中 E001 本月实际出勤 20 天，当月应出勤 22 天

When 运行薪资批量处理工具

Then payroll_YYYY_MM.csv 中张三一行的数据为：
     - 出勤工资 = 10000 × (20 ÷ 22) ≈ 9090.91
     - 奖金 = 10000 × 20% = 2000.00
     - 应发工资 = 9090.91 + 2000.00 = 11090.91
     - 个税 = 11090.91 × 10% = 1109.09（适用 8001～17000 档）
     - 实发工资 = 11090.91 − 1109.09 = 9981.82
  And 所有金额均精确到小数点后两位
```

---

#### AC-HP-2：不同部门奖金规则独立匹配

```
Given bonus_rules.csv 中：
     - 研发部 A 级奖金比例 20%
     - 市场部 A 级奖金比例 15%
  And employees.csv 中王五（研发部，基本工资 8000，A 级）
  And employees.csv 中李四（市场部，基本工资 8000，A 级）
  And 两人本月均满勤（出勤 = 应出勤天数）

When 运行薪资批量处理工具

Then 王五的奖金 = 1600.00 元
 And 李四的奖金 = 1200.00 元
 And 两人奖金不相同，体现部门差异
```

---

#### AC-HP-3：成功生成部门汇总文件

```
Given 研发部有 3 名员工，计算后实发工资分别为 9981.82、8500.00、12000.00
  And 市场部有 2 名员工，实发工资分别为 7200.00、9000.00

When 运行薪资批量处理工具

Then dept_summary.csv 包含且仅包含两行数据（不含表头）：
     - 研发部，3，30481.82
     - 市场部，2，16200.00
  And 部门实发工资总额与逐人实发工资之和完全一致（BigDecimal 累加，无舍入误差）
```

---

#### AC-HP-4：应发工资恰好落在个税免征额内时税额为零

```
Given employees.csv 中员工赵六（基本工资 4000，C 级绩效）
  And bonus_rules.csv 中 C 级奖金比例为 0%
  And attendance.csv 中赵六本月满勤

When 运行薪资批量处理工具

Then 赵六的应发工资 = 4000.00
 And 赵六的个税 = 0.00
 And 赵六的实发工资 = 4000.00
```

---

#### AC-HP-5：多员工批量处理后输出文件行数与输入员工数一致

```
Given employees.csv 中共有 50 名员工数据，全部字段合法
  And bonus_rules.csv 和 attendance.csv 均包含对应的完整记录

When 运行薪资批量处理工具

Then payroll_YYYY_MM.csv 包含 50 行数据（不含表头）
 And dept_summary.csv 的行数等于员工所跨越的不同部门数量
 And 工具以退出码 0 正常结束
```

---

### Sad Path

---

#### AC-SP-1：员工部门字段为空时，不抛 NullPointerException，给出明确提示

```
Given employees.csv 中员工"孙七"（工号: E007）的部门字段为空字符串

When 工具尝试用空部门名称去 bonus_rules.csv 中匹配奖金规则

Then 工具不抛出 NullPointerException
 And 错误日志/报告中包含"员工 E007 部门信息缺失，已跳过该员工"
 And 其余员工的薪资计算不受影响，正常写入输出文件
 And 工具以非零退出码结束，提示"处理完成，但存在 1 条错误记录"
```

---

#### AC-SP-2：CSV 文件缺少表头行时，不抛 IllegalStateException，给出明确提示

```
Given employees.csv 文件内容不含表头行（第一行直接是数据）
  And 工具处理逻辑通过列名（如"基本工资"）访问字段

When 工具尝试以带表头配置（withHeader(...)）解析该文件并按列名读取

Then 工具不抛出 IllegalStateException
 And 工具输出错误提示："employees.csv 缺少表头行，请确认文件格式符合要求"
 And 工具以非零退出码终止，不生成任何输出文件
```

---

#### AC-SP-3：CSV 存在重复列名时，输出警告而非静默丢失数据

```
Given employees.csv 中存在两列均命名为"备注"

When 工具解析该文件

Then 工具输出警告："employees.csv 检测到重复列名：备注，将读取最后一列数据，请检查源文件"
 And 工具不因重复列名抛出异常，亦不静默丢失前一列"备注"的数据而无任何提示
 And 工具继续处理其他列，完成薪资计算
```

---

#### AC-SP-4：基本工资字段含非数字内容时，不抛 NumberFormatException，跳过并报告

```
Given employees.csv 中员工"周八"（工号: E008）的基本工资字段值为"N/A"

When 工具尝试将该字段解析为数值

Then 工具不抛出 NumberFormatException
 And 错误日志/报告中包含"员工 E008 基本工资格式无效（值: N/A），已跳过该员工"
 And 其余员工的薪资计算不受影响
 And 工具以非零退出码结束，提示存在无效数据
```

---

#### AC-SP-5：指定的输入文件不存在时，给出明确的文件路径错误提示

```
Given 用户指定的 employees.csv 路径（如 /data/employees.csv）对应的文件不存在

When 运行薪资批量处理工具

Then 工具输出错误提示："找不到输入文件：/data/employees.csv，请检查文件路径是否正确"
 And 工具不生成任何输出文件
 And 工具以非零退出码退出
```

---

#### AC-SP-6：attendance.csv 中找不到某员工出勤记录时，使用满勤并发出警告

```
Given employees.csv 中有员工"吴九"（工号: E009）
  And attendance.csv 中不存在工号 E009 的记录

When 工具尝试查找 E009 的出勤数据

Then 工具输出警告："员工 E009 在 attendance.csv 中无出勤记录，已按满勤处理"
 And 工具以满勤（出勤天数 = 应出勤天数）计算 E009 的薪资
 And 工具正常完成处理，在警告摘要中列出所有此类员工
```

---

#### AC-SP-7：整数除法截断导致薪资错误（负面示例，验证 BigDecimal 必要性）

```
Given 员工实际出勤 20 天，应出勤 22 天，基本工资 10000 元
  And 若使用整数除法：int result = 10000 * 20 / 22

When 执行该计算

Then 整数截断结果为 9090（丢失小数部分 .91），与正确值 9090.91 相差 0.91 元
 And 正确实现应使用 BigDecimal，如：
     new BigDecimal("10000")
       .multiply(new BigDecimal("20"))
       .divide(new BigDecimal("22"), 2, RoundingMode.HALF_UP)
     = 9090.91
 And 工具的实现应通过此计算场景的精度验证
```

---

## 附：业务流程与 commons-csv 依赖关系

```
  HR 系统          考勤系统         管理层配置
     │                │                 │
     ▼                ▼                 ▼
employees.csv   attendance.csv   bonus_rules.csv
     │                │                 │
     └────────────────┴─────────────────┘
                       │
              commons-csv 读取（解析）
                       │
                       ▼
            ┌─────────────────────┐
            │   薪资计算引擎       │
            │  BigDecimal 精度    │
            │  奖金规则匹配       │
            │  分段个税计算       │
            └─────────────────────┘
                       │
              commons-csv 写出（生成）
                       │
          ┌────────────┴────────────┐
          ▼                         ▼
  payroll_YYYY_MM.csv        dept_summary.csv
          │                         │
          ▼                         ▼
   员工确认 / 银行代发          财务部门做账
```
