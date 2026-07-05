# commons-csv 源码理解指南

## 1. 阅读目标与路径

这份指南按“先建立全局心智模型，再沿着与新需求最相关路径深挖”组织，兼顾两种场景：

- 自学：按建议顺序自己读代码。
- 授课：直接拿图、测试清单、given/when/then 讲解。

建议阅读顺序：

1. [`CSVFormat`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVFormat.java:2606>)：看“配置对象”能表达什么规则。
2. [`CSVParser`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVParser.java:601>)：看“配置何时真正落地为运行时行为”。
3. [`CSVRecord`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVRecord.java:125>)：看“header 元数据如何影响一行记录的访问体验”。
4. 相关测试：先看 parser/header 测试，再看 record 测试，最后看 issue regression 测试。

---

## 2. 项目整体心智模型

`commons-csv` 可先理解成 3 层：

- `CSVFormat`：不可变配置对象。定义 delimiter、quote、header、duplicate header mode、是否允许缺失列名、是否忽略 header 大小写、是否跳过 header record 等规则。
- `CSVParser`：运行时执行者。负责读输入、初始化 header 元数据、逐行产出 `CSVRecord`。
- `CSVRecord`：单行数据视图。既支持按下标访问，也支持按 header 名访问；其行为依赖 parser 构建出的 header map。

对本次培训需求 `Strict Header Schema Validation Mode`，最关键不是 lexer/字符级解析细节，而是 header 初始化路径：

`CSVFormat.Builder` -> `CSVFormat` -> `CSVParser.createHeaders()` -> `CSVRecord`

原因：

- 新需求本质是“在解析初始化阶段校验 header schema”。
- 现有代码里，真正同时拿到“配置规则”和“实际 header 行”的位置，就是 [`CSVParser.createHeaders()`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVParser.java:601>)。

---

## 3. 当前生产代码主交互关系

下面图只画“理解 header-aware parsing 最需要知道的主干交互”，不画所有底层 token 细节。

### 3.1 C4 Dynamic 图（主图）

```plantuml
@startuml

!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Dynamic.puml

LAYOUT_TOP_DOWN()
LAYOUT_WITH_LEGEND()

Person(caller, "Caller", "Application code or test code")

System_Boundary(csv_boundary, "commons-csv parse flow") {
    Component(builder, "CSVFormat.Builder", "Java class", "Collects parsing and header rules")
    Component(format, "CSVFormat", "Java class", "Immutable parsing configuration")
    Component(parser, "CSVParser", "Java class", "Parses input and manages header metadata")
    Component(lexer, "Lexer", "Java class", "Tokenizes CSV input for parser")
    Component(headers, "CSVParser.Headers", "Java class", "Stores headerMap and headerNames")
    Component(record, "CSVRecord", "Java class", "Represents one parsed row")
}

Rel_D(caller, builder, "1. Configure delimiter, header mode, duplicate-header policy, missing-column policy, skipHeaderRecord, ignoreHeaderCase, etc.")
Rel_D(builder, format, "2. build()/get() returns immutable format")
Rel_D(caller, format, "3. parse(reader)")
Rel_D(format, parser, "4. Create parser with format")
Rel_D(parser, parser, "5. createHeaders() starts header initialization")
Rel_D(parser, lexer, "6. If header is auto-detected, nextRecord() reads first row via lexer", "when setHeader() has no explicit names")
Rel_D(parser, parser, "7. createEmptyHeaderMap()", "TreeMap if ignoreHeaderCase, else LinkedHashMap")
Rel_D(parser, headers, "8. Validate missing/duplicate headers and build headerMap/headerNames")
Rel_D(caller, parser, "9. iterator()/nextRecord()")
Rel_D(parser, lexer, "10. Read next CSV row tokens")
Rel_D(parser, record, "11. Construct CSVRecord(parser, values, ...)")
Rel_D(caller, record, "12. get(name) / toMap() / isMapped() / isSet() / isConsistent()")
Rel_D(record, parser, "13. Query parser.getHeaderMapRaw()")
Rel_D(parser, headers, "14. Return header metadata for named access and consistency checks")

SHOW_LEGEND()

@enduml
```

![c4-dynamic-diagram-for-commons-csv](./c4-dynamic-diagram-for-commons-csv.png)

### 3.2 如何读这张图

最值得盯住 5 到 8 步：

- 第 5 步：`CSVParser` 进入 header 初始化。
- 第 6 步：如果是 `setHeader()` 空参数模式，parser 先从输入中读第一行当 header。
- 第 7 步：根据 `ignoreHeaderCase` 选择 `TreeMap` 或 `LinkedHashMap`，见 [`createEmptyHeaderMap()`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVParser.java:588>)。
- 第 8 步：真正做 header 校验和建图，见 [`createHeaders()`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVParser.java:624>)。

`CSVRecord` 本身不负责校验 header schema。它只是消费 parser 已经建好的 header 元数据：

- 按名取值：[`CSVRecord.get(String)`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVRecord.java:125>)
- 一致性判断：[`CSVRecord.isConsistent()`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVRecord.java:234>)
- 转 map：[`CSVRecord.toMap()`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVRecord.java:345>)

---

## 4. `Strict Header Schema Validation Mode` 与现有代码的关系

### 4.1 需求落点判断

培训大纲里新需求第一版只关心 3 类规则：

- `requiredHeaders`
- `allowUnknownHeaders`
- `enforceHeaderOrder`

这 3 类规则都属于“header schema 校验”，最佳落点在 [`CSVParser.createHeaders()`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVParser.java:601>)，原因很直接：

- `CSVFormat.validate()` 只能检查静态配置之间是否自洽，见 [`CSVFormat.validate()`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVFormat.java:2606>)。
- 只有 `CSVParser.createHeaders()` 同时知道：
  - 格式配置里的 header 相关规则
  - 实际输入里的 header 行，或最终生效的显式 header 数组

所以新需求最自然挂载点是：

1. `CSVFormat.Builder` 新增 schema 相关配置。
2. `CSVFormat` 保存这些不可变配置。
3. `CSVParser.createHeaders()` 在现有“缺失列名/重复列名校验”之后，继续做 schema 校验。
4. 若失败，直接在 parser 初始化阶段抛异常。
5. 若成功，后续 `CSVRecord` 无需理解 schema 规则，只消费通过校验后的 header map。

### 4.2 主图里已经覆盖了哪些部分

已经覆盖。重点就是主图第 5 到 8 步：

- 第 5 步：进入 header 初始化。
- 第 6 步：决定 header 来源。
- 第 7 步：创建 header 容器。
- 第 8 步：做 header 校验并建立 `headerMap/headerNames`。

如果以后实现 `Strict Header Schema Validation Mode`，最可能就是把新逻辑插入第 8 步附近。

### 4.3 把新需求映射到现有逻辑

可以这样理解：

- `requiredHeaders`
  - 现有代码已能检查“有没有空 header”“有没有重复 header”。
  - 新增规则要检查“必需 header 集合是否齐全”。
  - 这一步应在 `headerRecord` 确定后、`CSVRecord` 产生前完成。

- `allowUnknownHeaders`
  - 现有代码没有“多余列”概念，只做缺失/重复检查。
  - 新增规则要比较“实际 header 集合”与“schema 允许集合”。

- `enforceHeaderOrder`
  - 现有 `headerMap` 支持按名取值，天然对顺序不敏感。
  - 新规则要显式比较“headerNames 顺序”与“schema 顺序”。
  - 所以这条规则更依赖 `headerNames`，不只是 `headerMap`。

### 4.4 这对课堂讲解有个重要启发

`commons-csv` 当前 header 设计核心目标是“让业务代码尽量按名字取值，而不是依赖列顺序”。  
新需求 `enforceHeaderOrder` 恰好是在这个现有设计之上，额外引入“顺序也是契约”的场景约束。

这正适合拿来讲：

- 现有抽象擅长什么
- 新需求在挑战哪部分默认假设
- 为什么要先写 spec，再写测试

---

## 5. 与新需求最相关的生产代码

### 5.1 `CSVFormat`

关键点：

- builder 收集 header 相关配置。
- `validate()` 只做静态配置校验，不碰输入内容。

重点阅读：

- [`CSVFormat.Builder#setHeader(String...)`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVFormat.java:621>)
- [`CSVFormat.Builder#setAllowMissingColumnNames(boolean)`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVFormat.java:349>)
- [`CSVFormat.Builder#setDuplicateHeaderMode(DuplicateHeaderMode)`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVFormat.java:480>)
- [`CSVFormat.Builder#setIgnoreHeaderCase(boolean)`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVFormat.java:727>)
- [`CSVFormat.Builder#setSkipHeaderRecord(boolean)`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVFormat.java:861>)
- [`CSVFormat.validate()`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVFormat.java:2606>)

理解重点：

- `CSVFormat` 更像“规则载体”。
- 它知道“允许什么配置”，但不知道“输入文件 header 最终长什么样”。
- 所以它不是新需求最终落地处，只是配置入口。

### 5.2 `CSVParser`

关键点：

- `createEmptyHeaderMap()` 决定 header name 查找容器是否大小写不敏感。
- `createHeaders()` 决定 header 来源，并做现有 header 校验。

重点阅读：

- [`createEmptyHeaderMap()`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVParser.java:588>)
- [`createHeaders()`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVParser.java:601>)
- [`getHeaderMap()`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVParser.java:705>)
- [`getHeaderMapRaw()`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVParser.java:719>)
- [`getHeaderNames()`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVParser.java:736>)

`createHeaders()` 当前已做 4 件事：

1. 决定 header 来源：显式 header 还是首行自动探测。
2. 处理 `skipHeaderRecord`。
3. 检查缺失列名是否允许。
4. 检查重复 header 是否允许，并构建 `headerMap/headerNames`。

新需求很像第 5 件事：

5. 根据 schema 做“缺列/多列/顺序”校验。

### 5.3 `CSVRecord`

关键点：

- 不保存独立 header map。
- 通过 parser 回看 header map。

重点阅读：

- [`get(String)`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVRecord.java:125>)
- [`isConsistent()`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVRecord.java:234>)
- [`isMapped(String)`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVRecord.java:246>)
- [`isSet(String)`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVRecord.java:269>)
- [`putIn(Map)`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVRecord.java:291>)
- [`toMap()`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVRecord.java:345>)

理解重点：

- `get(String)` 依赖 header map。
- `isConsistent()` 当前只看“header map 大小 == values.length”。
- `toMap()` 与 `putIn()` 对重复 header 采取“后写覆盖前写”的效果，所以最后一个同名列生效。

---

## 6. 从测试入手理解与新需求相关的现有行为

先说结论：`src/test` 里**还没有**直接名为 `Strict Header Schema Validation Mode` 的测试。  
但已经有一组非常贴近该需求的“邻近测试”。这些测试能帮你快速理解未来实现应挂在哪、会影响什么。

### 6.1 测试清单：最相关类与方法

#### `CSVFormatTest`

- [`testDuplicateHeaderElements`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVFormatTest.java:144>)
- [`testDuplicateHeaderElementsFalse`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVFormatTest.java:161>)
- [`testDuplicateHeaderElementsTrue`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVFormatTest.java:172>)
- [`testDuplicateHeaderElementsTrueContainsEmpty1`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVFormatTest.java:183>)
- [`testDuplicateHeaderElementsTrueContainsEmpty2`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVFormatTest.java:188>)
- [`testDuplicateHeaderElementsTrueContainsEmpty3`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVFormatTest.java:193>)

#### `CSVDuplicateHeaderTest`

- [`testCSVFormat`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVDuplicateHeaderTest.java:275>)
- [`testCSVParser`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVDuplicateHeaderTest.java:308>)

#### `CSVParserTest`

- [`testHeader`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVParserTest.java:1045>)
- [`testHeaderComment`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVParserTest.java:1064>)
- [`testHeaderMissing`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVParserTest.java:1080>)
- [`testHeaderMissingWithNull`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVParserTest.java:1095>)
- [`testHeadersMissing`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVParserTest.java:1103>)
- [`testHeadersMissingException`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVParserTest.java:1111>)
- [`testHeadersMissingOneColumnException`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVParserTest.java:1117>)
- [`testHeadersWithNullColumnName`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVParserTest.java:1123>)
- [`testIgnoreCaseHeaderMapping`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVParserTest.java:1137>)
- [`testMappedButNotSetAsOutlook2007ContactExport`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVParserTest.java:1275>)
- [`testProvidedHeader`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVParserTest.java:1607>)
- [`testProvidedHeaderAuto`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVParserTest.java:1627>)
- [`testRepeatedHeadersAreReturnedInCSVRecordHeaderNames`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVParserTest.java:1647>)
- [`testSkipAutoHeader`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVParserTest.java:1672>)
- [`testSkipHeaderOverrideDuplicateHeaders`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVParserTest.java:1684>)
- [`testSkipSetAltHeaders`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVParserTest.java:1696>)
- [`testSkipSetHeader`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVParserTest.java:1708>)

#### `CSVRecordTest`

- [`testDuplicateHeaderGet`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVRecordTest.java:98>)
- [`testDuplicateHeaderToMap`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVRecordTest.java:113>)
- [`testGetString`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVRecordTest.java:141>)
- [`testGetStringInconsistentRecord`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVRecordTest.java:148>)
- [`testGetStringNoHeader`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVRecordTest.java:154>)
- [`testIsConsistent`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVRecordTest.java:186>)
- [`testIsInconsistent`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVRecordTest.java:196>)
- [`testToMap`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVRecordTest.java:345>)
- [`testToMapWithNoHeader`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVRecordTest.java:351>)
- [`testToMapWithShortRecord`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVRecordTest.java:361>)

#### issue regression tests

- [`JiraCsv247Test.testHeadersMissingOneColumnWhenAllowingMissingColumnNames`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/issues/JiraCsv247Test.java:40>)
- [`JiraCsv247Test.testHeadersMissingThrowsWhenNotAllowingMissingColumnNames`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/issues/JiraCsv247Test.java:66>)
- [`JiraCsv264Test.testJiraCsv264`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/issues/JiraCsv264Test.java:52>)
- [`JiraCsv264Test.testJiraCsv264WithGapAllowEmpty`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/issues/JiraCsv264Test.java:65>)
- [`JiraCsv264Test.testJiraCsv264WithGapDisallow`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/issues/JiraCsv264Test.java:78>)
- [`JiraCsv211Test.testJiraCsv211Format`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/issues/JiraCsv211Test.java:34>)

---

## 7. 用 given / when / then 理解这些测试

下面不逐个机械解释全部测试，而是按“理解新需求最关键的知识点”分组。

### 7.1 配置层校验：`CSVFormatTest` 与 `CSVDuplicateHeaderTest.testCSVFormat`

#### `CSVFormatTest.testDuplicateHeaderElements`

- given：显式 header 数组 `["A", "A"]`
- when：`CSVFormat.DEFAULT.builder().setHeader(header).get()`
- then：格式对象创建成功，且 header 原样保留

说明：

- 默认模式下，`CSVFormat` 并不一律拒绝重复 header。
- 这能帮助你理解：`CSVFormat` 只是配置载体，不是“所有 schema 约束都默认严格”的对象。

#### `CSVFormatTest.testDuplicateHeaderElementsFalse`

- given：显式 header `["A", "A"]`，同时 `setAllowDuplicateHeaderNames(false)`
- when：构造 `CSVFormat`
- then：抛 `IllegalArgumentException`

说明：

- 这对应 [`CSVFormat.validate()`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVFormat.java:2625>) 里的静态配置校验。
- 对未来新需求启发：如果 schema 配置本身自相矛盾，适合放在 `CSVFormat.validate()`；如果要比对真实输入 header，则不能只放这里。

#### `CSVFormatTest.testDuplicateHeaderElementsTrueContainsEmpty2`

- given：header 中有空名字，`DuplicateHeaderMode.ALLOW_EMPTY`
- when：构造 `CSVFormat`
- then：允许通过

说明：

- 这帮助你理解 `DuplicateHeaderMode` 不是简单布尔值，而是 3 态策略。
- 未来做 `allowUnknownHeaders` 时，也最好避免草率做成含义模糊的布尔组合。

#### `CSVDuplicateHeaderTest.testCSVFormat`

- given：参数化组合，覆盖 duplicate mode、missing column name、ignore header case、不同 header 数组
- when：构造 `CSVFormat`
- then：要么成功保留配置，要么在 builder/get 时抛异常

说明：

- 这是“配置层矩阵测试”。
- 课堂上很适合用来讲“把规则空间枚举出来，再用参数化测试压缩样例”的思路。

### 7.2 解析初始化层校验：`CSVParserTest`、`CSVDuplicateHeaderTest.testCSVParser`、`JiraCsv247Test`、`JiraCsv264Test`

#### `CSVParserTest.testHeader`

- given：输入首行 `a,b,c`，格式 `withHeader()`
- when：parse 后迭代记录，再按名字取值
- then：`record.get("a") / get("b") / get("c")` 都成立

说明：

- 这是自动探测 header 的基本路径。
- 对应主图第 6 步：parser 从首行读 header，再构建 `headerMap`。

#### `CSVParserTest.testHeaderMissing`

- given：首行 `a,,c`，允许缺失列名
- when：`withHeader().withAllowMissingColumnNames().parse(in)`
- then：能正常解析；已命名列可按名字访问

说明：

- 对应 [`createHeaders()`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVParser.java:630>) 中 `blankHeader` 分支。
- 这说明“缺失列名是否允许”是 parser 初始化时做的，不是 record 访问时才做。

#### `CSVParserTest.testHeadersMissingException`

- given：首行有缺失列名，但未开启 `allowMissingColumnNames`
- when：parse 并触发 header 初始化
- then：抛 `IllegalArgumentException`

说明：

- 直接命中 [`createHeaders()`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVParser.java:631>)。
- 这几乎就是未来 `requiredHeaders` / `allowUnknownHeaders` / `enforceHeaderOrder` 应该采用的失败时机范式：**parser 初始化即失败**。

#### `CSVDuplicateHeaderTest.testCSVParser`

- given：参数化 header 输入；format 用 `setHeader()` 自动探测 header
- when：parse
- then：有效组合成功，无效组合抛异常；成功时 `getHeaderNames()` 与期望一致

说明：

- 这是“运行时 header 校验矩阵测试”。
- 新需求最像它：也是一组规则，对一组实际 header 做验收。
- 实现 `Strict Header Schema Validation Mode` 时，最值得模仿的现有测试骨架就是这类参数化 parser 测试。

#### `JiraCsv247Test.testHeadersMissingOneColumnWhenAllowingMissingColumnNames`

- given：header 行 `a,,c,d,e`，允许缺失列名
- when：parse 并读取 header names 与后续 record
- then：header names 包含空字符串位置，records 仍能按下标读取完整值

说明：

- 这说明 header 校验通过后，parser 不会因为某些列没名字就丢失数据列本身。
- 对未来新需求启发：`requiredHeaders` 校验失败应在初始化时直接阻断；一旦通过，record 数据访问路径应尽量不变。

#### `JiraCsv264Test.testJiraCsv264WithGapAllowEmpty` / `testJiraCsv264WithGapDisallow`

- given：header 中间有多个空名字，且 `allowMissingColumnNames(true)`
- when：分别用 `ALLOW_EMPTY` 与 `DISALLOW`
- then：前者通过，后者失败

说明：

- 这说明“允许缺失列名”与“允许空名字重复”是两层不同规则。
- 未来设计 schema mode 时，也要小心不要把“允许 unknown header”与“允许重复/空 header”混成一条规则。

### 7.3 record 消费层行为：`CSVRecordTest`

#### `CSVRecordTest.testDuplicateHeaderGet`

- given：header `A,A,B,B`
- when：读取 `record.get("A")`、`record.get("B")`
- then：返回最后一个同名列的值：`2`、`6`

说明：

- 原因在 [`createHeaders()`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVParser.java:645>)：`headerMap.put(header, i)` 会让后出现的同名 header 覆盖前面下标。
- 这说明当前实现对重复 header 的命名访问语义是“last wins”。

#### `CSVRecordTest.testDuplicateHeaderToMap`

- given：同样的重复 header 输入
- when：`record.toMap()`
- then：map 中同名 key 也只保留最后一个值

说明：

- 对应 [`putIn(Map)`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVRecord.java:291>) 与 [`toMap()`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVRecord.java:345>)。
- 未来如果 schema mode 不允许 unknown/duplicate headers，这类“后写覆盖前写”副作用可以被更早阻断。

#### `CSVRecordTest.testGetStringInconsistentRecord`

- given：header map 被人为扩成比实际 values 更长
- when：`record.get("fourth")`
- then：抛 `IllegalArgumentException`

说明：

- 对应 [`CSVRecord.get(String)`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVRecord.java:136>)。
- 这说明 `CSVRecord` 防御的是“header map 与当前 record 值数量不一致”，不是“schema 是否满足业务契约”。

#### `CSVRecordTest.testIsInconsistent`

- given：header map 被篡改为比 values 更多
- when：`record.isConsistent()`
- then：返回 `false`

说明：

- 对应 [`isConsistent()`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVRecord.java:234>)。
- 未来 `Strict Header Schema Validation Mode` 不应复用 `isConsistent()` 语义，因为它现在只表示“列数一致性”，不是“schema 契约一致性”。

#### `CSVRecordTest.testToMapWithNoHeader`

- given：没有 header map
- when：`toMap()`
- then：返回空 map

说明：

- 这提醒你：record 层 API 当前对“没有 header 元数据”是宽容的。
- 新需求若要更严格，最好仍放在 parser 初始化期，不要把 record API 改得处处抛异常。

### 7.4 显式 header 与自动探测 header：`CSVParserTest.testProvidedHeader*` / `testSkip*`

这组测试适合课堂上扩展讲：

- `testProvidedHeader`：显式 header 如何工作
- `testProvidedHeaderAuto`：自动探测 header 如何工作
- `testSkipAutoHeader`、`testSkipSetHeader`、`testSkipSetAltHeaders`：`skipHeaderRecord` 如何影响“首行是数据还是 schema/header”

对新需求最关键的启发：

- `Strict Header Schema Validation Mode` 必须先明确“schema 来源”。
- 如果显式 schema 与输入 header 同时存在，是否比较它们、何时跳过首行，都需要在 spec 里写清楚。

---

## 8. 站在新需求角度，现有代码最可能改动哪

如果以后实现 `Strict Header Schema Validation Mode`，最可能影响这些点：

### 8.1 `CSVFormat.Builder` / `CSVFormat`

新增 schema 相关配置字段，例如：

- `requiredHeaders`
- `allowUnknownHeaders`
- `enforceHeaderOrder`

这里负责：

- 表达配置
- 保存不可变状态
- 做静态配置合法性检查

### 8.2 `CSVParser.createHeaders()`

这里最可能新增：

- 将 `headerRecord` 归一化成“实际 header 集合/序列”
- 对照 schema：
  - 是否缺少 required headers
  - 是否包含 unknown headers
  - 顺序是否匹配
- 失败即抛异常

这是未来实现第一优先阅读点。

### 8.3 测试新增方向

最自然新测试入口：

- 新增参数化 parser 测试，风格参考 [`CSVDuplicateHeaderTest.testCSVParser`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVDuplicateHeaderTest.java:308>)
- 针对显式/自动 header 两种来源分别覆盖
- 针对顺序敏感与不敏感两种情形覆盖

---

## 9. 建议的自学 / 授课讲解顺序

### 9.1 自学顺序

1. 先看主图，理解 `CSVFormat -> CSVParser -> CSVRecord` 主链路。
2. 读 [`CSVParser.createHeaders()`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVParser.java:601>)。
3. 对照读：
   - [`CSVParserTest.testHeader`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVParserTest.java:1045>)
   - [`CSVParserTest.testHeadersMissingException`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVParserTest.java:1111>)
   - [`CSVDuplicateHeaderTest.testCSVParser`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVDuplicateHeaderTest.java:308>)
4. 再读 [`CSVRecord.get(String)`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVRecord.java:125>)、[`toMap()`](</Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVRecord.java:345>)。
5. 对照读：
   - [`CSVRecordTest.testDuplicateHeaderGet`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVRecordTest.java:98>)
   - [`CSVRecordTest.testDuplicateHeaderToMap`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVRecordTest.java:113>)
   - [`CSVRecordTest.testIsInconsistent`](</Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVRecordTest.java:196>)

### 9.2 授课顺序

1. 先讲“为什么 header schema 校验应发生在 parser 初始化阶段”。
2. 放主图，重点讲第 5 到 8 步。
3. 用 `testHeader` 与 `testHeadersMissingException` 讲“成功路径/失败路径”。
4. 用 `CSVDuplicateHeaderTest.testCSVParser` 讲“参数化测试如何覆盖规则矩阵”。
5. 用 `CSVRecordTest.testDuplicateHeaderGet` 讲“当前行为副作用：重复 header 最后一个生效”。
6. 最后再引出新需求：现有设计哪里能复用，哪里需要新增 spec。

---

## 10. 一句话总结

理解 `commons-csv` 与本次新需求，最重要不是把整个项目所有类都背下来，而是抓住这条主线：

`CSVFormat` 负责表达规则，`CSVParser.createHeaders()` 负责把规则应用到真实 header，`CSVRecord` 负责消费已经建立好的 header 元数据。

`Strict Header Schema Validation Mode` 若要实现得自然、改动面可控，最核心扩展点就是 `CSVParser.createHeaders()`。
