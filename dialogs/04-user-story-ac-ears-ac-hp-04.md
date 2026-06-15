# 子需求 04：考勤缺勤扣款正确计算

---

## 一、用户故事（User Story）

**作为** 企业 HR 专员或财务人员，  
**我想** 通过一个自动化工具，读取 HR 系统导出的员工信息 CSV、管理层配置的奖金规则 CSV 和考勤系统导出的出勤记录 CSV，按规则自动计算每位员工的奖金和个税，并生成工资条 CSV 和部门汇总 CSV，  
**以便** 我无需手工在 Excel 中进行繁琐的跨表计算，能够快速、准确地完成每月薪资核算，并将结果直接导入银行代发系统和财务系统完成出账。

---

## 二、BDD 风格验收条件（Acceptance Criteria）

### Happy Path

#### AC-HP-04：考勤缺勤扣款正确计算

**Given** 员工李四基本工资为 6,000 元，当月应出勤 22 天，实际出勤 20 天（请假 2 天），  
**When** 工具执行计算，  
**Then** 李四实际基本工资 = 6,000 × (20/22) ≈ 5,454.55 元（精确到分），  
　　　奖金和个税在调整后基本工资基础上计算，  
　　　工资条中体现扣款后的应发工资。

---

### Sad Path

#### AC-SP-06：attendance.csv 与 employees.csv 工号不匹配

**Given** `attendance.csv` 中存在工号 `EMP999`，但该工号在 `employees.csv` 中不存在，  
**When** 工具执行关联匹配，  
**Then** 工具忽略 `attendance.csv` 中无法匹配的孤立记录，  
　　　记录警告日志，说明哪些工号在 `employees.csv` 中未找到，  
　　　在 `employees.csv` 中存在但 `attendance.csv` 中缺失的员工，出勤天数按满勤处理，并记录警告。

---

## 三、EARS 格式需求描述

### 3.2 薪资计算需求（考勤调整部分）

**EARS-CALC-01**（Event-driven）  
When processing each employee record, the payroll processor shall calculate the adjusted base salary by multiplying the base salary by the ratio of days worked to total working days in the month.

---

### 3.4 关联匹配需求

**EARS-MATCH-01**（If/Then — Unwanted behavior）  
If an employee ID appears in `attendance.csv` but not in `employees.csv`, then the payroll processor shall ignore that attendance record and log a warning identifying the unmatched employee ID.

**EARS-MATCH-02**（If/Then — Unwanted behavior）  
If an employee in `employees.csv` has no matching record in `attendance.csv`, then the payroll processor shall treat that employee as having worked all scheduled days in the month and log a warning identifying the employee ID.

---

*文档生成日期：2026-06-15*  
*适用范围：企业员工薪资批量处理工具 v1.0 需求阶段 — 子需求 04*
