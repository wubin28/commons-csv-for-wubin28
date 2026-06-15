## Me:
```
/openspec-explore 请你参考"需求 - 企业员工薪资批量处理工具"和"需求在业务层面对commons-csv的依赖"，为我起草一个 user story ，要求以"作为 ...... ，我想 ...... ，以便 ......"格式编写用户故事，然后附上"given ... when ... then ... "格式的从用户视角出发的若干关键 happy path 和若干关键的 sad path 的 BDD 风格的 acceptance criteria ，以便我手工验收该用户故事，并进而生成自动化测试。之后再根据上述user story和acceptance criteria，为我生成EARS格式的需求描述，以便清晰地表达需求。请以 markdown 格式将你生成的上述用户故事+验收条件+EARS，保存到 dialogs/java-payroll-csv-processor-user-story-and-acceptance-criteria-and-ears.md 文件中。

下面是"需求- 企业员工薪资批量处理工具"： 【 

**功能描述**
- 读取员工信息 CSV （姓名、部门、基本工资）。
- 按规则计算奖金和个税。
- 生成工资条 CSV ，并按部门汇总。
】

下面是"需求在业务层面对 commons-csv 的依赖 "： 【 

这类"薪资批量处理工具"本质上是在做**跨系统的数据搬运 + 规则计算 + 再导出**。而很多企业场景里，系统之间最通用、最容易落地的数据交换格式就是**CSV（ Excel 另存为）**，因此 commons-csv 会出现在**输入**和**输出**两个关键环节。

---

### 1）整体业务流程（ CSV 在哪里出现）

- HR 系统导出员工基础信息：`employees.csv`
- 管理层或 HR 配置奖金规则：`bonus_rules.csv`
- 考勤系统导出出勤情况：`attendance.csv`
- 本工具：
  - 用**commons-csv 读取**上述 CSV 。
  - 在 Java 中执行薪资计算逻辑。
  - 用**commons-csv 写出**结果 CSV 。
- 财务系统或银行代发系统导入：`payroll.csv`、`dept_summary.csv`

---

### 2） CSV 输入来源（为什么需要读取 CSV）

- **employees.csv**：工号、姓名、部门、基本工资、入职日期（通常由 HR 系统按月导出）
- **bonus_rules.csv**：部门、绩效等级、奖金比例（通常由管理层配置，按季度更新）
- **attendance.csv**：工号、出勤天数、请假天数（通常由考勤系统导出）

很多组织没有统一的 Java API 或数据库直连权限给到"薪资计算脚本/工具"。但 HR 专员几乎都能做到"导出 CSV"。所以**CSV 往往是唯一稳定的数据入口**，自然需要 commons-csv 来解析。

---

### 3） CSV 输出目标（为什么需要写出 CSV）

- **payroll_YYYY_MM.csv**：姓名、应发工资、个税、实发工资
  - 用途：发给员工确认，或导入银行代发系统

- **dept_summary.csv**：部门、人数、工资总额
  - 用途：提交财务部做账、汇总

同样地，财务系统和银行系统也常见"只支持上传 CSV"的方式，因此需要 commons-csv 把计算结果稳定地写回 CSV 。

---

### 核心结论

commons-csv 在这个需求里扮演的是：

**在"人工 Excel/CSV 流程"与"Java 自动化计算逻辑"之间的桥梁。**
】
```