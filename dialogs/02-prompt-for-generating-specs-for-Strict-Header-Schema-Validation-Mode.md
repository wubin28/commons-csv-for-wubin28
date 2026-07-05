## Me:
```
$superpowers:brainstorming 请阅读本目录下的commons-csv开源项目的源代码，并阅读理解该项目的材料 @dialogs/01-1-understanding-the-source-code.md ，特别是其中的“## 4. `Strict Header Schema Validation Mode` 与现有代码的关系”、“## 5. 与新需求最相关的生产代码”、“## 6. 从测试入手理解与新需求相关的现有行为”、“## 7. 用 given / when / then 理解这些测试”、“## 8. 站在新需求角度，现有代码最可能改动哪”，然后按照下面的要求，为我在该源代码基础上新增`Strict Header Schema Validation Mode`功能到第一版3类规则（requiredHeaders, allowUnknownHeaders, enforceHeaderOrder， 参见 @/Users/binwu/OOR/remote-vault-on-mac-mini-4/my-workspace/my-training-outlines/2026-07-01-securities-company-ai-coding-training-by-zhuren/wiki/02-drafting-training-outline-ai-coding-v7.md.md 中的“## 六、实战项目说明”中的内容）的spec，以便我用TDD来生成测试代码与生产代码，从而保证既实现了新功能，又不会破坏已有代码的业务逻辑。请将你的完整回复以markdown格式保存到 @/Users/binwu/OOR/katas/commons-csv/dialogs/02-1-generating-specs-for-Strict-Header-Schema-Validation-Mode.md.md 文件中。下面是要求：
1）我打算依次实现上述3个新增的规则，即 requiredHeaders -> allowUnknowHeaders -> enforceHeaderOrder，请你按照这个次序组织spec内容，以便我分3步来实现；
2）每个新增规则的spec内容，要求至少包括：
2.1）该规则在业务上的why（包括没有该新规则所导致的痛点，并用业务实例来说明）；
2.2）功能上的what（包括该规则的功能描述、happy path的输入输出、边界条件、sad path的异常情况等，其中功能描述需要用英文EARS格式，参见 @/Users/binwu/OOR/remote-vault-on-mac-mini-4/my-knowledge-base/EARS/wiki/what-is-EARS-Easy-Approach-to-Requirements-Syntax.md）；
2.3）用given-when-then格式给出的happy path和sad path测试用例（包括揭示业务意图的测试用例名称），以便我接下来能用TDD来生成测试代码与生产代码；
2.4）该规则在现有代码中最可能改动的地方（包括生产代码和测试代码），要求每一处改动都要提供修改之前的代码和修改之后的代码，以便我审阅。
```

## codex with gpt-5.4 medium:
```
• 用 superpowers:brainstorming 先走设计流程。先读项目上下文、RTK.md、用户点名材料，再提一个澄清问题。

• Explored
  └ Read RTK.md, 01-1-understanding-the-source-code.md

• Ran rtk grep --files .
  └ grep: option `--files' is ambiguous
    usage: grep [-abcdDEFGHhIiJLlMmnOopqRSsUVvwXxZz] [-A num] [-B num] [-C[num]]
        [-e pattern] [-f file] [--binary-files=value] [--color=when]
        [--context[=num]] [--directories=action] [--label] [--line-buffered]
        [--null] [pattern] [file ...]

• PostToolUse hook (completed)
  hook context:

• PostToolUse hook (completed)
  hook context:

• PostToolUse hook (completed)
  hook context:

• PreToolUse hook (completed)
  hook context: <context_guidance>
      <tip>
        When you intend to PROCESS the output (filter, count, parse, aggregate), use ctx_batch_execute(commands, queries) for multiple
        commands or ctx_execute(language: "javascript", code: "...") for one — the raw output stays in the sandbox and only what you print
        enters your conversation. Shell stays the right surface when you intend to OBSERVE a short fixed output or when you are mutating
        state (git, mkdir, rm, mv, navigation); if you use ctx_execute(language: "shell"), write syntax for the host shell.
      </tip>
    </context_guidance>

• Ran rtk git log --oneline -5
  └ 58ce011e docs: added the c4-dynamic-diagram-for-commons-csv.png diagram
    880da0bb docs: Added guidelines for understanding commons-csv source code and related interactions
    66a83820 Bump actions/upload-artifact from 6.0.0 to 7.0.0
    f40411f6 Bump github/codeql-action from 4.32.5 to 4.32.6
    3ae9bc44 Use new Apache Commons CSV Oak leaf logo.

• PostToolUse hook (completed)
  hook context:

───────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────

• 先补项目结构与关键代码。再问1个边界问题，锁定 spec 默认假设。

• Ran rtk rg --files src/main/java src/test/java dialogs
  └ dialogs/02-prompt-for-generating-specs-for-Strict-Header-Schema-Validation-Mode.md
    dialogs/c4-dynamic-diagram-for-commons-csv.png
    … +55 lines (ctrl + t to view transcript)
    src/test/java/org/apache/commons/csv/issues/JiraCsv257Test.java
    src/test/java/org/apache/commons/csv/issues/JiraCsv263Test.java

• PostToolUse hook (completed)
  hook context:

• PostToolUse hook (completed)
  hook context:

• PostToolUse hook (completed)
  hook context:

• PostToolUse hook (completed)
  hook context:

• PostToolUse hook (completed)
  hook context:

• Explored
  └ Read what-is-EARS-Easy-Approach-to-Requirements-Syntax.md, CSVParser.java, CSVFormat.java, 02-drafting-training-outline-ai-coding-
  v7.md.md

───────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────

• 有个外部材料路径不存在，先定位真实文件名。再读最相关测试，避免 spec 偏。

• Explored
  └ Read CSVFormatTest.java

• Ran rtk find /Users/binwu/OOR/remote-vault-on-mac-mini-4/my-workspace/my-training-outlines -iname
  │ '*02-drafting-training-outline-ai-coding-v7*'
  └ 1F 1D:

    ...ities-company-ai-coding-training-by-zhuren/wiki/ 02-drafting-training-outline-ai-coding-v7.md

• PostToolUse hook (completed)
  hook context:

• PostToolUse hook (completed)
  hook context:

• PostToolUse hook (completed)
  hook context:

• PostToolUse hook (completed)
  hook context:

• PostToolUse hook (completed)
  hook context:

• Explored
  └ Read CSVDuplicateHeaderTest.java, CSVParserTest.java, CSVRecordTest.java

───────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────

• 已定位外部训练文档真实文件名少1个 .md。还差 header 相关现有测试脉络，继续缩小到命中点。

• Explored
  └ Read 02-drafting-training-outline-ai-coding-v7.md

• Ran rtk rg -n "validate\(|allowMissingColumnNames|duplicateHeaderMode|getHeader\(|ignoreHeaderCase|skipHeaderRecord|copy\(|equals\(|
  │ hashCode\(" src/main/java/org/apache/commons/csv/CSVFormat.java
  └ 232:        private boolean allowMissingColumnNames;
    240:        private DuplicateHeaderMode duplicateHeaderMode;
    … +70 lines (ctrl + t to view transcript)
    3132:    public CSVFormat withSkipHeaderRecord(final boolean skipHeaderRecord) {
    3133:        return builder().setSkipHeaderRecord(skipHeaderRecord).get();

• Ran rtk rg -n "header|Header|duplicate|missing|ignoreHeaderCase|skipHeaderRecord" src/test/java/org/apache/commons/csv/CSVParserTest.java
  │ src/test/java/org/apache/commons/csv/CSVRecordTest.java src/test/java/org/apache/commons/csv/CSVFormatTest.java src/test/java/org/
  │ apache/commons/csv/CSVDuplicateHeaderTest.java
  └ src/test/java/org/apache/commons/csv/CSVFormatTest.java:63:    public enum Header {
    src/test/java/org/apache/commons/csv/CSVFormatTest.java:144:    void testDuplicateHeaderElements() {
    … +501 lines (ctrl + t to view transcript)
    src/test/java/org/apache/commons/csv/CSVDuplicateHeaderTest.java:330:                Assertions.assertEquals(expected,
    parser.getHeaderNames(), "HeaderNames");

• PostToolUse hook (completed)
  hook context:

• PostToolUse hook (completed)
  hook context:

• PostToolUse hook (completed)
  hook context:

• PostToolUse hook (completed)
  hook context:

• Explored
  └ Read CSVFormat.java

───────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────

• 关键歧义先定，不然 spec 会偏：

  这3条规则要校验哪种 header 来源？

  1. 只校验输入文件首行解析出来的实际 header。
  2. 同时校验两种来源：输入文件首行 header，和调用方显式传入 CSVFormat.Builder.setHeader("...") 形成的生效 header。
  3. 只校验调用方显式传入 header。

  我建议选 2。现有 CSVParser.createHeaders() 最终都会收敛成 headerRecord，spec 与测试会更完整。

───────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────


› 2


• UserPromptSubmit hook (completed)
  hook context: CAVEMAN MODE ACTIVE (full). Drop articles/filler/pleasantries/hedging. Fragments OK. Code/commits/security: write normal.

• UserPromptSubmit hook (completed)
  hook context:

• 下个边界：schema 比较大小写。现有代码已有 ignoreHeaderCase。新规则建议复用它。确认下。

• requiredHeaders、allowUnknownHeaders、enforceHeaderOrder 在比较 header 名时，要不要复用现有 ignoreHeaderCase 语义？

  我建议：要复用。
  含义：

  - ignoreHeaderCase=false 时，AccountId 与 accountid 视为不同 header。
  - ignoreHeaderCase=true 时，3条新规则都按大小写不敏感比较。
  - enforceHeaderOrder=true 时，只放宽名字大小写，不放宽位置；顺序仍逐列比较。

  这样最贴近现有 createEmptyHeaderMap() 和重复 header 测试矩阵。


› 要复用


• UserPromptSubmit hook (completed)
  hook context: CAVEMAN MODE ACTIVE (full). Drop articles/filler/pleasantries/hedging. Fragments OK. Code/commits/security: write normal.

• UserPromptSubmit hook (completed)
  hook context:

• 再锁1个边界：规则名里用户写 allowUnknowHeaders，像笔误。spec 里要不要统一写成 allowUnknownHeaders，并把 allowUnknowHeaders 只当培训材料别
  名？

• 再锁 1 个边界：allowUnknowHeaders 像笔误。

  spec 要不要统一写 allowUnknownHeaders，allowUnknowHeaders 只当培训材料里别名/原文引用？


› 是笔误。统一改为allowUnknownHeaders


• UserPromptSubmit hook (completed)
  hook context: CAVEMAN MODE ACTIVE (full). Drop articles/filler/pleasantries/hedging. Fragments OK. Code/commits/security: write normal.

• UserPromptSubmit hook (completed)
  hook context:

• 路径已定：

  - 校验来源：两种都校验，最终都落到生效 headerRecord
  - 大小写：复用 ignoreHeaderCase
  - 规则名：统一 allowUnknownHeaders

  我建议 3 种 spec 组织法：

  1. 按规则分3阶段。推荐。
     优点：完全贴合你要做 TDD 顺序 requiredHeaders -> allowUnknownHeaders -> enforceHeaderOrder。每阶段都能独立产出测试、最小实现、回归范
     围。最适合培训与分步提交。

  2. 按代码落点分层。
     先写 CSVFormat 配置，再写 CSVParser.createHeaders() 校验，再写测试矩阵。优点：贴近实现。缺点：业务 why 与测试意图会被打散，不利于先写
     spec 再写测试。

  3. 按场景分组。
     先自动探测 header，再显式 header，再 case-insensitive/sad path。优点：读起来像用户故事。缺点：3条规则交叉，首版实现顺序不清。

  我推荐 1。因为你目标不是直接改代码，是先产出能驱动 TDD 3 步走 spec。

  先给设计第 1 段：spec 骨架。

  - 文档先写共同背景：
      - 目标：在 parser 初始化阶段做 strict header schema validation
      - 非目标：alias、类型校验、record 行级规则、printer schema、多 profile
      - 术语：effective header、schema header set、actual header、unknown header、required header
      - 全局约束：
          - 两种 header 来源都校验
          - 名字比较复用 ignoreHeaderCase
          - 失败时在 parser 初始化阶段抛 IllegalArgumentException
          - 不改 CSVRecord 对外行为，除非 parser 初始化已失败

  - 然后按 3 个规则分 3 大章，每章固定模板：
      - Business Why
      - Functional Spec
      - EARS Requirements
      - Given/When/Then Tests
      - Likely Code Changes Before/After
      - TDD Step Boundary

  这段设计对不对？如果对，我下一条给第 2 段：3 个规则各自 API 形状与行为边界。


› 对


• UserPromptSubmit hook (completed)
  hook context: CAVEMAN MODE ACTIVE (full). Drop articles/filler/pleasantries/hedging. Fragments OK. Code/commits/security: write normal.

• UserPromptSubmit hook (completed)
  hook context:

• 第 2 段：API 形状与行为边界

  我建议首版 API 放 CSVFormat.Builder，再落到不可变 CSVFormat。不新建 mode enum。理由：现有 header 规则都走 builder 布尔/集合配置，最小惊
  扰。

  建议新增：

  CSVFormat.Builder setRequiredHeaders(String... requiredHeaders)
  CSVFormat.Builder setAllowUnknownHeaders(boolean allowUnknownHeaders)
  CSVFormat.Builder setEnforceHeaderOrder(boolean enforceHeaderOrder)

  CSVFormat 对应新增只读 getter：

  String[] getRequiredHeaders()
  boolean getAllowUnknownHeaders()
  boolean getEnforceHeaderOrder()

  默认值建议：

  - requiredHeaders = null 或空数组
    含义：不启用 “必需列缺失” 校验

  - allowUnknownHeaders = true
    含义：保持现有宽松兼容，未知列默认允许

  - enforceHeaderOrder = false
    含义：保持现有按名访问为主，默认不要求顺序

  行为边界建议：

  - 只有当 format.getHeader() != null 时，新规则才有意义。
    原因：现有无 header 模式下，CSVRecord.get(name) 本来不可用。

  - requiredHeaders 只检查“必须存在”，不要求 schema 完整列举全部允许列。
  - allowUnknownHeaders=false 时，允许列集合定义为：
      - 若显式设置 setHeader("...")，允许列集合 = 显式 header 集合
      - 再并入 requiredHeaders 不额外增加语义，因为它应为允许集合子集；若不是，视为配置矛盾

  - enforceHeaderOrder=true 只有在存在显式 schema 顺序基准时才启用。
    我建议：顺序基准 = setHeader("...") 提供顺序
    原因：只靠 requiredHeaders 无法表达“非 required 但允许出现列” 应插在哪

  - 配置矛盾在 CSVFormat.validate() 还是 parser 初始化报错？
    我建议分层：
      - 静态矛盾放 CSVFormat.validate()，如 enforceHeaderOrder=true 但无显式 setHeader("...")
      - 运行时对比输入 header 放 CSVParser.createHeaders()

  这样首版 3 步实现会很稳：

  1. requiredHeaders
     可只依赖实际生效 header 集合

  2. allowUnknownHeaders
     需要显式 setHeader("...") 作为允许集合基准

  3. enforceHeaderOrder
     需要显式 setHeader("...") 作为顺序基准

  这段设计对不对？如果对，我下一条给第 3 段：每条规则具体 spec 内容框架与异常语义。

  › 对


• UserPromptSubmit hook (completed)
  hook context: CAVEMAN MODE ACTIVE (full). Drop articles/filler/pleasantries/hedging. Fragments OK. Code/commits/security: write normal.

• UserPromptSubmit hook (completed)
  hook context:

• 第 3 段：规则级异常语义、测试边界、改动落点。你点头后，我直接写完整 spec 到目标文件。

• 规则级设计

  requiredHeaders

  - 业务意图：
      - 提前拦截“关键列缺失”。
      - 典型例子：券商导入 CSV 必须有 accountId、tradeDate、amount。缺任意1列，后续映射、风控、入库都会连锁失败。

  - 运行时规则：
      - 解析器拿到 effective header 后，检查每个 required header 是否存在。
      - 比较规则复用 ignoreHeaderCase。
      - 缺失即在 parser 初始化阶段抛 IllegalArgumentException。

  - 边界：
      - requiredHeaders 为空：不启用。
      - 输入有额外列：此规则不管，交给 allowUnknownHeaders。
      - 顺序不一致：此规则不管，交给 enforceHeaderOrder。

  allowUnknownHeaders

  - 业务意图：
      - 提前拦截“供应商偷偷加列/拼错列名/传错模板”。
      - 典型例子：应为 amount，对方传 ammount；若放过，业务可能把错误文件当合法文件继续跑。

  - 运行时规则：
      - 仅当 allowUnknownHeaders=false 时启用。
      - 允许集合基准 = 显式 setHeader("...") 定义 schema。
      - effective header 中只要出现不在允许集合内列名，即抛 IllegalArgumentException。
      - 比较规则复用 ignoreHeaderCase。

  - 静态约束：
      - 若 allowUnknownHeaders=false 但没有显式 setHeader("...")，CSVFormat.validate() 直接报配置错误。
      - 原因：没有完整允许集合基准，无法判断 unknown。

  enforceHeaderOrder

  - 业务意图：
      - 处理“列名都对但顺序错” 仍有业务风险场景。
      - 典型例子：下游既有链路按固定列序比对、签名、模板版本管控；顺序错说明模板版本错。

  - 运行时规则：
      - 仅当 enforceHeaderOrder=true 时启用。
      - 顺序基准 = 显式 setHeader("...") 顺序。
      - effective header 长度、位置、列名逐项比较。
      - 比较规则复用 ignoreHeaderCase，但不放宽位置。
      - 任一位置不一致，即抛 IllegalArgumentException。

  - 静态约束：
      - 若 enforceHeaderOrder=true 但没有显式 setHeader("...")，CSVFormat.validate() 直接报配置错误。

  改动落点

  - 生产代码最可能改：
      - src/main/java/org/apache/commons/csv/CSVFormat.java
          - Builder 新增3个字段、setter
          - CSVFormat 新增3个不可变字段、getter
          - copy()/equals()/hashCode()/toString()/validate() 补新字段

      - src/main/java/org/apache/commons/csv/CSVParser.java
          - createHeaders() 末尾插入 schema 校验
          - 可能抽私有方法：
              - validateRequiredHeaders(...)
              - validateUnknownHeaders(...)
              - validateHeaderOrder(...)

  - 测试代码最可能改：
      - src/test/java/org/apache/commons/csv/CSVFormatTest.java
          - builder/getter/equals/hashCode/validate 静态配置测试

      - src/test/java/org/apache/commons/csv/CSVParserTest.java
          - happy/sad path 场景测试

      - 可选新增更聚焦类：
          - src/test/java/org/apache/commons/csv/CSVStrictHeaderSchemaValidationTest.java
          - 如果你想把新需求测试与历史 parser 测试隔离

  TDD 顺序

  1. requiredHeaders
      - 先 parser 场景测试
      - 再最小 builder/getter
      - 再 createHeaders() 集合校验

  2. allowUnknownHeaders
      - 先 validate() 配置错误测试
      - 再 parser unknown header 测试

  3. enforceHeaderOrder
      - 先 validate() 配置错误测试
      - 再 parser 顺序不符测试

  这段对，就下一步：我写完整 markdown spec 到
  dialogs/02-1-generating-specs-for-Strict-Header-Schema-Validation-Mode.md.md
  并把“修改前/修改后代码” 示例一起补全。
  › 对


• UserPromptSubmit hook (completed)
  hook context: CAVEMAN MODE ACTIVE (full). Drop articles/filler/pleasantries/hedging. Fragments OK. Code/commits/security: write normal.

• UserPromptSubmit hook (completed)
  hook context:

• 现在写 spec 文件。先补精确代码片段，保证“修改前/修改后” 基于现有源码，不瞎写。

• Ran rtk sed -n '220,320p' src/main/java/org/apache/commons/csv/CSVFormat.java
  └         }

    … +97 lines (ctrl + t to view transcript)
             *
             * @return a new CSVFormat instance.

• PostToolUse hook (completed)
  hook context:

• Ran rtk sed -n '588,690p' src/main/java/org/apache/commons/csv/CSVParser.java
  └     private Map<String, Integer> createEmptyHeaderMap() {
            return format.getIgnoreHeaderCase() ?
    … +99 lines (ctrl + t to view transcript)
        public String getHeaderComment() {
            return headerComment;

• Ran rtk sed -n '2558,2648p' src/main/java/org/apache/commons/csv/CSVFormat.java
  └             sb.append("NullString=<").append(nullString).append('>');
            }
    … +87 lines (ctrl + t to view transcript)
         * @deprecated Use {@link Builder#setAllowDuplicateHeaderNames(boolean) Builder#setAllowDuplicateHeaderNames(true)}
         */

• Ran rtk sed -n '1540,1705p' src/main/java/org/apache/commons/csv/CSVFormat.java
  └      * Gets one of the predefined formats from {@link CSVFormat.Predefined}.
         *
    … +162 lines (ctrl + t to view transcript)

        /**

• Ran rtk sed -n '260,345p' src/test/java/org/apache/commons/csv/CSVDuplicateHeaderTest.java
  └             Arguments.of(DuplicateHeaderMode.ALLOW_ALL,   true,  true, new String[] {"A", "a", null, null}, true)
            );
    … +73 lines (ctrl + t to view transcript)
        }
    }

• Ran rtk sed -n '1820,2038p' src/main/java/org/apache/commons/csv/CSVFormat.java
  └         return delimiter;
        }
    … +215 lines (ctrl + t to view transcript)
        /**
         * Tests whether comments are supported by this format.

• PostToolUse hook (completed)
  hook context:

• PostToolUse hook (completed)
  hook context:

• PostToolUse hook (completed)
  hook context:

• PostToolUse hook (completed)
  hook context:

• PostToolUse hook (completed)
  hook context:

───────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────

• 现在落盘。内容会按 3 步实现顺序组织，含 why / what / EARS / Given-When-Then / before-after code。

```