# 理解 commons-csv 源代码：C4 Dynamic 架构图指南

本文档目的：帮助你通过 C4 Dynamic Diagram 理解 `commons-csv` 生产代码中主要 Java 类之间的交互关系，并梳理与培训大纲中即将新开发的需求 `Strict Header Schema Validation Mode` 相关的类交互。

两张图均可直接复制到 https://www.plantuml.com/plantuml 在线渲染。

---

## 一、主图：CSV 解析（读）流程的 C4 Dynamic 架构图

### 1.1 范围说明

按你的确认，本图只覆盖 **CSV 解析（读）流程**，不覆盖 CSV 写出（打印）流程，因为新需求 `Strict Header Schema Validation Mode` 只涉及解析路径（header 校验发生在解析初始化阶段）。

### 1.2 涉及的核心类

| 类 | 角色 |
| --- | --- |
| `CSVFormat` | 不可变的格式定义，是 `parse()` 的入口 |
| `CSVParser` | 驱动解析、构建 header 映射、产出记录迭代器 |
| `Lexer` | 把字符流切分为 Token（词法分析） |
| `ExtendedBufferedReader` | 带前瞻(lookahead)能力的缓冲读取器 |
| `Token` | 可变的词法单元容器（类型 + 内容） |
| `CSVRecord` | 不可变的单条已解析记录 |

### 1.3 关键调用序列（来源：源码逐行追踪）

1. 客户端调用 `CSVFormat.parse(Reader)` （`CSVFormat.java:1895` 附近）
2. `CSVFormat.parse()` 调用 `CSVParser.parse(Reader, CSVFormat)` （`CSVParser.java:397`）
3. 经 `CSVParser.Builder.get()` 构造 `new CSVParser(...)` （`CSVParser.java:557`）
4. 构造函数内创建 `new ExtendedBufferedReader(reader, charset, trackBytes)` 与 `new Lexer(format, extendedBufferedReader)` （`CSVParser.java:562`, `Lexer.java:54`）
5. 构造函数调用 `createHeaders()` （`CSVParser.java:564` 调用，方法体 `CSVParser.java:601-656`）
6. `createHeaders()` 读取 `format.getHeader()`；若需要从首行读取表头，调用 `nextRecord()` （`CSVParser.java:604-622`）
7. `nextRecord()` 循环调用 `lexer.nextToken(reusableToken)` （`CSVParser.java:893`）
8. `Lexer.nextToken()` 通过 `ExtendedBufferedReader.read()/lookAhead()` 读字符，返回填充好的 `Token`（类型如 TOKEN/EORECORD/EOF/COMMENT）（`Lexer.java:235`）
9. `nextRecord()` 汇总字段，构造 `new CSVRecord(this, values, comment, recordNumber, ...)` （`CSVParser.java:925`）
10. `createHeaders()` 用读到的表头逐列建 `headerMap`，按 `format.getDuplicateHeaderMode()`（`DuplicateHeaderMode` 枚举）与 `format.getAllowMissingColumnNames()` 做重复列/缺失列名校验，返回 `Headers`（`CSVParser.java:625-655`）
11. 客户端通过 `parser.iterator()` 迭代，`Iterator.next()` 再次调用 `nextRecord()`，产出后续 `CSVRecord`（`CSVParser.java:874-929`）

### 1.4 PlantUML 代码（可直接粘贴到 plantuml.com）

```plantuml
@startuml
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Dynamic.puml

LAYOUT_TOP_DOWN()
LAYOUT_WITH_LEGEND()

Person(client, "Client Code", "调用 CSVFormat.parse(...) 读取 CSV 文件")

System_Boundary(csv, "Apache Commons CSV") {
    Container(csvFormat, "CSVFormat", "Java Class", "不可变格式定义；parse()/print() 的入口")
    Container(csvParser, "CSVParser", "Java Class", "驱动解析、构建 header 映射、产出记录迭代器")
    Container(lexer, "Lexer", "Java Class", "把字符流切分为 Token")
    Container(extBufReader, "ExtendedBufferedReader", "Java Class", "带前瞻能力的缓冲读取器")
    Container(token, "Token", "Java Class", "可变的词法单元容器（类型+内容）")
    Container(csvRecord, "CSVRecord", "Java Class", "不可变的单条已解析记录")
}

Rel_D(client, csvFormat, "1: parse(Reader)")
Rel_D(csvFormat, csvParser, "2: CSVParser.parse(reader, format)")
Rel_D(csvParser, extBufReader, "3: new ExtendedBufferedReader(reader, charset, trackBytes)")
Rel_R(csvParser, lexer, "4: new Lexer(format, extBufReader)")
Rel_D(csvParser, csvParser, "5: createHeaders()")
Rel_R(csvParser, lexer, "6: nextRecord() -> lexer.nextToken(reusableToken)")
Rel_D(lexer, extBufReader, "7: read() / lookAhead()")
Rel_U(lexer, token, "8: 填充 Token(type, content)")
Rel_U(lexer, csvParser, "9: 返回填充好的 Token")
Rel_D(csvParser, csvRecord, "10: new CSVRecord(parser, values, comment, recordNumber, ...)")
Rel_U(csvParser, client, "11: iterator().next() 返回 CSVRecord")

SHOW_LEGEND()
@enduml
```

---

## 二、与 `Strict Header Schema Validation Mode` 需求相关的类交互分析

### 2.1 需求回顾（来自 v7 培训大纲 6.4-6.5）

新功能：`Strict Header Schema Validation Mode`。第一版只做 3 类规则：

- `requiredHeaders`：必须包含哪些列
- `allowUnknownHeaders`：是否允许出现未声明的额外列
- `enforceHeaderOrder`：是否强制列顺序

目标：在**解析初始化阶段**就显式校验，而不是把问题拖到后续业务代码。

### 2.2 结论：现有主图是否已覆盖这部分交互？

**没有完全覆盖。** 原因：

- 主图第 10 步（`createHeaders()` 内部构建 `headerMap`/`headerNames` 并做重复列、缺失列名校验）**已经画出**，对应 `CSVParser.java:601-656`。这是新功能的**插入点**（hook point）：具体在 `CSVParser.java:653` 附近，即 `headerMap`/`headerNames` 构建完毕、`return new Headers(...)` 之前。
- 但 `requiredHeaders`、`allowUnknownHeaders`、`enforceHeaderOrder` 这 3 条规则涉及的字段和校验逻辑**当前代码库中不存在**——`CSVFormat` 目前只有 `headers`、`headerComments`、`skipHeaderRecord`、`allowMissingColumnNames`、`duplicateHeaderMode`、`ignoreHeaderCase` 这些已有字段（见下表），没有对应新规则的字段和 getter。因此这部分交互**没有**在主图中画出，需要补一张"提议中（proposed）"的 C4 Dynamic 图。

`CSVFormat` 中已有的、与 header 相关的字段（供对照，说明新字段将加在同一批字段旁边）：

| 字段名 | 类型 | 位置 |
| --- | --- | --- |
| `headers` | `String[]` | `CSVFormat.java:246` |
| `headerComments` | `String[]` | `CSVFormat.java:244` |
| `skipHeaderRecord` | `boolean` | `CSVFormat.java:264` |
| `allowMissingColumnNames` | `boolean` | `CSVFormat.java:232` |
| `duplicateHeaderMode` | `DuplicateHeaderMode` | `CSVFormat.java:240` |
| `ignoreHeaderCase` | `boolean` | `CSVFormat.java:250` |

### 2.3 提议中的交互（新增部分）的 PlantUML 代码

图中标注 `[PROPOSED]` 的元素为新功能需要新增的部分；未标注的为复用现有代码。

```plantuml
@startuml
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Dynamic.puml

LAYOUT_TOP_DOWN()
LAYOUT_WITH_LEGEND()

Person(client, "Client Code", "构造带 schema 规则的 CSVFormat 并解析 CSV")

System_Boundary(csv, "Apache Commons CSV（含 Strict Header Schema Validation Mode 提议改动）") {
    Container(csvFormatBuilder, "CSVFormat.Builder", "Java Class", "[PROPOSED 新增方法] setRequiredHeaders(...) / setAllowUnknownHeaders(boolean) / setEnforceHeaderOrder(boolean)")
    Container(csvFormat, "CSVFormat", "Java Class", "[PROPOSED 新增字段] requiredHeaders / allowUnknownHeaders / enforceHeaderOrder")
    Container(csvParser, "CSVParser", "Java Class", "既有 createHeaders()；[PROPOSED 新增] validateHeaderSchema(Headers)")
    Container(headers, "Headers（CSVParser 内部类）", "Java Class", "既有：headerMap, headerNames")
    Container(exception, "CSVException / IllegalArgumentException", "Java Class", "[PROPOSED] 新增或复用异常类型，携带违反的具体规则信息")
}

Rel_D(client, csvFormatBuilder, "1: setRequiredHeaders(...).setAllowUnknownHeaders(false).setEnforceHeaderOrder(true)")
Rel_D(csvFormatBuilder, csvFormat, "2: build() 生成携带新字段的 CSVFormat")
Rel_D(client, csvParser, "3: CSVFormat.parse(reader)")
Rel_D(csvParser, csvParser, "4: createHeaders()  [既有, CSVParser.java:601]")
Rel_R(csvParser, headers, "5: 构建 headerMap / headerNames  [既有, CSVParser.java:625-651]")
Rel_D(csvParser, csvParser, "6: validateHeaderSchema(headers)  [PROPOSED, 插入点 CSVParser.java:653 之前]")
Rel_R(csvParser, csvFormat, "7: 读取 getRequiredHeaders() / getAllowUnknownHeaders() / getEnforceHeaderOrder()  [PROPOSED getters]")
Rel_D(csvParser, exception, "8a: 若违反规则 -> throw new CSVException(...)  [PROPOSED]")
Rel_U(csvParser, client, "8b: 若校验通过 -> 正常返回 CSVParser 实例，继续迭代")

SHOW_LEGEND()
@enduml
```

### 2.4 落地建议（供后续 spec / TDD 参考，非本次实现范围）

- 新增字段放在 `CSVFormat` 与现有 header 相关字段（`headers`、`allowMissingColumnNames`、`duplicateHeaderMode` 等，见 2.2 表格）同一区域，并在 `Builder` 上加对应 `set*` 方法，遵循现有不可变构建风格。
- 校验逻辑建议作为 `CSVParser` 新私有方法 `validateHeaderSchema(Headers)`，在 `createHeaders()` 方法体末尾、`return new Headers(...)` 语句（`CSVParser.java:653` 附近）之前调用，这样可以复用已经解析好的 `headerMap`/`headerNames`，无需重新读取输入流。
- 三条规则的校验顺序建议：先查 `requiredHeaders`（缺失即报错）-> 再查 `allowUnknownHeaders`（多余列即报错，若为 false）-> 最后查 `enforceHeaderOrder`（顺序不一致即报错）。这个顺序不影响本文档的图示，属于后续实现细节，留给 spec 阶段确认。
