# 子需求 03：奖金计算规则正确应用

---

## 一、用户故事（User Story）

**作为** 企业 HR 专员或财务人员，  
**我想** 通过一个自动化工具，读取 HR 系统导出的员工信息 CSV、管理层配置的奖金规则 CSV 和考勤系统导出的出勤记录 CSV，按规则自动计算每位员工的奖金和个税，并生成工资条 CSV 和部门汇总 CSV，  
**以便** 我无需手工在 Excel 中进行繁琐的跨表计算，能够快速、准确地完成每月薪资核算，并将结果直接导入银行代发系统和财务系统完成出账。

---

## 二、BDD 风格验收条件（Acceptance Criteria）

### Happy Path

#### AC-HP-03：奖金计算规则正确应用

**Given** `bonus_rules.csv` 中某部门"技术部"的绩效 A 等奖金比例为 20%，  
　　　`employees.csv` 中员工张三属于技术部，基本工资为 10,000 元，绩效等级为 A，  
　　　出勤无异常（满勤），  
**When** 工具执行计算，  
**Then** 张三的奖金 = 10,000 × 20% = 2,000 元，  
　　　应发工资 = 10,000 + 2,000 = 12,000 元，  
　　　并按国家个税规定计算个税后写入工资条。

---

### Sad Path

#### AC-SP-04：奖金规则中部门未匹配

**Given** `employees.csv` 中某员工属于"市场部"，  
　　　但 `bonus_rules.csv` 中不存在"市场部"的奖金规则，  
**When** 工具执行奖金计算，  
**Then** 该员工的奖金视为 0 元，  
　　　工具记录警告日志，说明哪个部门的奖金规则未找到，  
　　　该员工仍正常出现在 `payroll_YYYY_MM.csv` 中，奖金列为 0。

---

## 三、EARS 格式需求描述

### 3.2 薪资计算需求（奖金部分）

**EARS-CALC-02**（Event-driven）  
When processing each employee record, the payroll processor shall look up the applicable bonus ratio from `bonus_rules.csv` by matching the employee's department and performance grade.

**EARS-CALC-03**（Conditional）  
Where a matching bonus rule exists for an employee's department and performance grade, the payroll processor shall calculate the bonus as: adjusted base salary × bonus ratio.

**EARS-CALC-04**（If/Then — Unwanted behavior）  
If no bonus rule exists for an employee's department, then the payroll processor shall set that employee's bonus to zero and log a warning identifying the unmatched department.

---

*文档生成日期：2026-06-15*  
*适用范围：企业员工薪资批量处理工具 v1.0 需求阶段 — 子需求 03*
