# 如何用 Superpowers 的两个 Code Review Skill 审查 payroll-csv-processor

> 适用环境：GitHub Copilot CLI + Claude Sonnet 4.6 大模型  
> 日期：2026-06-01  
> 仓库：`wubin28/commons-csv`，目录：`payroll-csv-processor/`

---

## 背景

[Superpowers](https://github.com/obra/superpowers) 是一套面向 AI 编程助手的技能框架，内置了一整套软件开发方法论。其中与 Code Review 相关的两个技能是：

| Skill | 作用 | 调用时机 |
|-------|------|----------|
| `requesting-code-review` | 派发一个 reviewer subagent 对代码进行独立审查，返回 Strengths / Issues(Critical / Important / Minor) / Assessment | 完成某个功能、准备合并前、想获得新鲜视角时 |
| `receiving-code-review` | 指导如何技术性地评估 reviewer 反馈，而非盲目执行，逐项验证后再处理 | 收到 reviewer 反馈后、准备实施建议前 |

---

## 整体工作流

```
你 → /superpowers:requesting-code-review + 提示词
         ↓
   Copilot 派发 reviewer subagent（使用 code-reviewer.md 模板）
         ↓
   Reviewer 返回：Strengths / Issues / Assessment
         ↓
你 → /superpowers:receiving-code-review + 粘贴 reviewer 反馈
         ↓
   Copilot 帮你验证反馈、排优先级、逐项处理
```

---

## Step 1：使用 `/superpowers:requesting-code-review`

### 调用方式

在 Copilot CLI 对话中输入：

```
/superpowers:requesting-code-review
```

然后紧跟下面的提示词（可直接复制粘贴）：

---

### 提示词（复制此完整文本）

```
请对 payroll-csv-processor 目录下的生产代码和测试代码进行 code review。

## 实现描述（DESCRIPTION）

payroll-csv-processor 是一个基于 Apache Commons CSV 的薪资批处理器。
它读取三个 CSV 输入文件（员工名单、奖金规则、出勤记录），按部门匹配奖金规则，
计算每位员工的奖金和应发工资，并生成两个 CSV 输出文件：
- payroll_YYYY_MM.csv：逐人薪资明细
- dept_summary.csv：部门汇总（员工数、基本工资总计、奖金总计、应发总计）

处理过程中会记录警告：部门字段为空时跳过奖金计算；出勤记录中工号与员工名单不匹配时忽略该记录。

代码模块：
- PayrollProcessor.java：主处理入口，协调读取、计算、写出
- BonusCalculator.java：奖金 = 基本工资 × 奖金比例（BigDecimal 精度）
- CsvReader.java：通用 CSV 读取工具
- CsvConfigurationException.java、DuplicateHeaderException.java：自定义异常
- model/：Employee、BonusRule、AttendanceRecord、PayrollRecord、ProcessingSummary
- PayrollProcessorTest.java：集成测试，覆盖正常流程和 6 个边界场景

## 需求 / 计划（PLAN_OR_REQUIREMENTS）

该处理器须满足以下场景：
1. 标准流程：给定有效的员工、奖金规则、出勤记录，生成正确的薪资和部门汇总 CSV
2. 部门字段为空：跳过奖金计算并记录警告
3. 部门无对应奖金规则：奖金为 0
4. 奖金规则重复（同部门多条）：取第一条，忽略后续
5. 重复 CSV 表头：抛出 DuplicateHeaderException
6. 出勤记录工号不在员工名单：忽略该记录并记录警告

## Git 范围

先运行以下命令获取 SHA（在仓库根目录执行）：

```bash
# macOS / Linux (bash)
BASE_SHA=$(git log --oneline -- payroll-csv-processor/ | tail -1 | awk '{print $1}')
BASE_SHA=$(git rev-parse ${BASE_SHA}^)
HEAD_SHA=$(git rev-parse HEAD)
echo "BASE_SHA: $BASE_SHA"
echo "HEAD_SHA: $HEAD_SHA"
```

```powershell
# Windows PowerShell
$firstCommit = (git log --oneline -- payroll-csv-processor/ | Select-Object -Last 1).Split(' ')[0]
$BASE_SHA = git rev-parse "$firstCommit^"
$HEAD_SHA = git rev-parse HEAD
Write-Host "BASE_SHA: $BASE_SHA"
Write-Host "HEAD_SHA: $HEAD_SHA"
```

当前仓库的参考值（如 SHA 未变则可直接使用）：
- BASE_SHA: `1da709a99573f9eaa210857ed70769063d289bef`
- HEAD_SHA: `bee6f1912ba7e70df8304050c82cb060e7e03d60`

请使用上述 BASE_SHA 和 HEAD_SHA 派发 code reviewer subagent，
按照 requesting-code-review/code-reviewer.md 模板执行审查。
```

---

### Reviewer 将返回的格式

```
### Strengths
[具体指出哪些地方做得好，含文件:行号]

### Issues

#### Critical（必须修复）
[Bug、安全问题、数据丢失风险、功能损坏]

#### Important（应该修复）
[架构问题、缺失功能、错误处理缺陷、测试覆盖不足]

#### Minor（有则更好）
[代码风格、优化机会、文档打磨]

每个 issue 包含：文件:行号 / 问题描述 / 为何重要 / 如何修复

### Recommendations
[改进建议]

### Assessment
Ready to merge? [Yes | No | With fixes]
Reasoning: [1-2 句技术评估]
```

---

## Step 2：使用 `/superpowers:receiving-code-review`

### 调用方式

收到 reviewer 反馈后，在 Copilot CLI 中输入：

```
/superpowers:receiving-code-review
```

然后紧跟下面的提示词（将 `[REVIEWER_FEEDBACK]` 替换为实际反馈内容）：

---

### 提示词（复制此完整文本，替换占位符）

```
我刚收到了对 payroll-csv-processor 代码的 review 反馈，请帮我处理。

## Reviewer 反馈

[REVIEWER_FEEDBACK]

（将上方括号内容替换为 Step 1 中 reviewer 返回的完整反馈文本）

## 处理要求

请按照 receiving-code-review 技能的流程：
1. 逐项阅读反馈，对每条 issue 说明你的理解
2. 如有任何不清晰的条目，先停下来向我澄清，不要盲目实施
3. 在实施前验证每条建议是否适用于当前 payroll-csv-processor 代码库
4. 对于 Critical 和 Important 问题，逐项修复并在修复后运行测试验证：
   cd payroll-csv-processor && mvn test -Drat.skip=true
5. 如果某条建议你认为是错误的，请给出技术理由，不要盲目同意
6. 修复后直接说明做了什么，不需要感谢语

## 背景

- 项目路径：payroll-csv-processor/
- 构建命令：cd payroll-csv-processor && mvn test -Drat.skip=true
- 代码使用 Java + Apache Commons CSV，需满足 Checkstyle（无 tab、final 参数、无 star import 等）
```

---

## 注意事项

### 关于 `requesting-code-review`

- Reviewer subagent 是独立上下文，**不会看你的对话历史**，因此提示词中的 DESCRIPTION 和 PLAN_OR_REQUIREMENTS 必须写清楚
- Git SHA 必须是该仓库中真实存在的提交，否则 subagent 无法运行 `git diff`
- 如果 BASE_SHA 和 HEAD_SHA 相同（没有提交），reviewer 将看不到任何变更，需要先确认有 commit 记录

### 关于 `receiving-code-review`

- **不要在反馈提交前就开始实施**：先把所有条目读完，对不清楚的先问清楚
- **不要盲目同意**：如果建议与现有架构冲突，或者是 YAGNI（目前用不上），应推回并说明理由
- **逐项处理，每项单独测试**，不要批量修改后一起测试
- 修复后的回应格式：`"Fixed. [简述改了什么]"` — 不需要感谢，直接说明

### Severity 处理优先级

| Severity | 处理方式 |
|----------|----------|
| Critical | 立即修复，修复前不继续其他工作 |
| Important | 在进入下一步前修复 |
| Minor | 记录下来，可以之后处理 |

---

## 完整示例流程

```bash
# 1. 在 Copilot CLI 中调用 requesting-code-review
/superpowers:requesting-code-review
# 粘贴 Step 1 提示词 → 等待 reviewer subagent 返回结果

# 2. 阅读反馈，然后调用 receiving-code-review
/superpowers:receiving-code-review
# 粘贴 Step 2 提示词（将 [REVIEWER_FEEDBACK] 替换为实际反馈）
# → Copilot 帮你逐项验证并修复
```

---

## 参考资料

- [Superpowers GitHub 仓库](https://github.com/obra/superpowers)
- Skill 文件（本地安装路径）：
  - `requesting-code-review`: `~/.copilot/installed-plugins/superpowers-marketplace/superpowers/skills/requesting-code-review/SKILL.md`
  - `receiving-code-review`: `~/.copilot/installed-plugins/superpowers-marketplace/superpowers/skills/receiving-code-review/SKILL.md`
  - Reviewer 模板: `~/.copilot/installed-plugins/superpowers-marketplace/superpowers/skills/requesting-code-review/code-reviewer.md`
