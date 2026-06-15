# 子需求 05：CSV 输出文件可被下游系统直接导入

---

## 一、用户故事（User Story）

**作为** 企业 HR 专员或财务人员，  
**我想** 通过一个自动化工具，读取 HR 系统导出的员工信息 CSV、管理层配置的奖金规则 CSV 和考勤系统导出的出勤记录 CSV，按规则自动计算每位员工的奖金和个税，并生成工资条 CSV 和部门汇总 CSV，  
**以便** 我无需手工在 Excel 中进行繁琐的跨表计算，能够快速、准确地完成每月薪资核算，并将结果直接导入银行代发系统和财务系统完成出账。

---

## 二、BDD 风格验收条件（Acceptance Criteria）

### Happy Path

#### AC-HP-05：CSV 输出文件可被下游系统直接导入

**Given** 工具成功生成 `payroll_YYYY_MM.csv`，  
**When** 将该文件上传至银行代发系统或导入 Excel，  
**Then** 文件编码为 UTF-8（含 BOM 或无 BOM，视配置），  
　　　字段用英文逗号分隔，字符串字段在含特殊字符时自动加引号，  
　　　数字字段不含千分位符号，日期字段格式为 `YYYY-MM-DD`。

---

## 三、EARS 格式需求描述

### 3.3 输出生成需求（格式兼容性部分）

**EARS-OUT-04**（Ubiquitous）  
The payroll processor shall produce output CSV files encoded in UTF-8, using comma as the field delimiter, and enclosing fields containing commas, double-quotes, or newlines within double-quote characters.

---

*文档生成日期：2026-06-15*  
*适用范围：企业员工薪资批量处理工具 v1.0 需求阶段 — 子需求 05*
