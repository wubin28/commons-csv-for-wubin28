# 子需求 02：正常生成部门汇总报表

---

## 一、用户故事（User Story）

**作为** 企业 HR 专员或财务人员，  
**我想** 通过一个自动化工具，读取 HR 系统导出的员工信息 CSV、管理层配置的奖金规则 CSV 和考勤系统导出的出勤记录 CSV，按规则自动计算每位员工的奖金和个税，并生成工资条 CSV 和部门汇总 CSV，  
**以便** 我无需手工在 Excel 中进行繁琐的跨表计算，能够快速、准确地完成每月薪资核算，并将结果直接导入银行代发系统和财务系统完成出账。

---

## 二、BDD 风格验收条件（Acceptance Criteria）

### Happy Path

#### AC-HP-02：正常生成部门汇总报表

**Given** 薪资计算已成功完成（见 AC-HP-01），  
**When** 工具处理完毕，  
**Then** 在同一输出目录中生成 `dept_summary.csv`，  
　　　每行对应一个部门，包含：部门名称、人数、基本工资总额、奖金总额、个税总额、实发工资总额，  
　　　所有部门均出现，数值与 `payroll_YYYY_MM.csv` 中对应数据汇总一致。

---

### Sad Path

#### AC-SP-05：输出目录无写权限

**Given** 指定的输出目录存在，但当前用户对该目录无写权限，  
**When** 工具尝试写出 CSV 文件，  
**Then** 工具输出明确的权限错误提示，包含目录路径，  
　　　终止处理，不产生部分写入文件，  
　　　不抛出未捕获的异常导致堆栈信息暴露给用户。

---

## 三、EARS 格式需求描述

### 3.3 输出生成需求（部门汇总部分）

**EARS-OUT-02**（Event-driven）  
When all employee salary calculations are complete, the payroll processor shall write a department summary file named `dept_summary.csv` to the specified output directory, with one row per department, containing: department name, employee count, total base salary, total bonus, total individual income tax, and total net pay.

**EARS-OUT-05**（If/Then — Unwanted behavior）  
If the output directory is not writable, then the payroll processor shall report a permission error identifying the directory path and abort without producing partial output files.

---

*文档生成日期：2026-06-15*  
*适用范围：企业员工薪资批量处理工具 v1.0 需求阶段 — 子需求 02*
