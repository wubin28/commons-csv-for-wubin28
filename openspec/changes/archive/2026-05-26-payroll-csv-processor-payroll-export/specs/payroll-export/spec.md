## ADDED Requirements

### Requirement: 导出员工工资条 CSV
系统 SHALL 将薪资计算结果通过 `CSVPrinter` 写出 `payroll_YYYY_MM.csv`，每行包含：姓名、应发工资、个税、实发工资，文件名中的 `YYYY_MM` 为当前处理年月。

#### Scenario: 正常导出工资条 CSV
- **WHEN** 薪资计算成功完成，调用导出功能
- **THEN** 生成 `payroll_YYYY_MM.csv`，包含所有合法员工的姓名、应发工资、个税、实发工资，每列值精确到 2 位小数

#### Scenario: 文件名包含正确年月
- **WHEN** 以 2024 年 5 月为处理月份运行工具
- **THEN** 输出文件名为 `payroll_2024_05.csv`

### Requirement: 导出部门汇总 CSV
系统 SHALL 将各部门所有员工的实发工资合计写出 `department_summary_YYYY_MM.csv`，每行包含：部门名称、员工人数、实发工资合计。

#### Scenario: 正常导出部门汇总 CSV
- **WHEN** 薪资计算成功，多名员工属于同一部门
- **THEN** 该部门在 `department_summary_YYYY_MM.csv` 中只有一行，实发工资合计 = 各员工实发工资之和
