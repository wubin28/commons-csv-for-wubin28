## ADDED Requirements

### Requirement: 读取三个输入 CSV 并计算薪资
系统 SHALL 读取 `employees.csv`（工号、姓名、部门、基本工资、入职日期）、`bonus_rules.csv`（部门、绩效等级、奖金比例）和 `attendance.csv`（工号、出勤天数、请假天数），使用 `BigDecimal` 计算每位员工的应发工资（基本工资 × 出勤比例 + 奖金）、个税（按中国阶梯税率）和实发工资（应发工资 - 个税）。

#### Scenario: 正常员工数据的完整薪资计算
- **WHEN** 三个合法 CSV 文件均存在且数据完整，运行薪资批量处理工具
- **THEN** 每位员工的实发工资 = 应发工资 - 个税，金额使用 BigDecimal 精确计算，无浮点误差

#### Scenario: 按部门和绩效等级匹配奖金规则
- **WHEN** `bonus_rules.csv` 中存在与员工部门和绩效等级匹配的规则
- **THEN** 奖金 = 基本工资 × 对应奖金比例，计入应发工资

### Requirement: 使用 BigDecimal 保证金额精确性
系统 SHALL 对所有薪资金额使用 `BigDecimal` 类型，舍入模式 `HALF_UP`，保留 2 位小数，不使用 `double` 或 `float`。

#### Scenario: 金额不因浮点误差偏差
- **WHEN** 计算涉及小数的薪资金额
- **THEN** 输出 CSV 中的金额与预期值完全一致，不存在如 `0.0000000001` 的误差
