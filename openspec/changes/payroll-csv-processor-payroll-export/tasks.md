## AC-H1：正常薪资计算与工资条导出

- [ ] 1.1 [RED] 编写失败的集成测试：给定合法的 `employees.csv`、`bonus_rules.csv`、`attendance.csv`，断言输出的 `payroll_YYYY_MM.csv` 每行包含姓名、应发工资、个税、实发工资，且实发工资 = 应发工资 - 个税，金额使用 `BigDecimal` 精确比较
- [ ] 1.2 [GREEN] 实现 `PayrollProcessor`：用 `CSVParser`（`withFirstRecordAsHeader()`）读取三个输入文件，用 `BigDecimal` 计算应发工资（基本工资 + 奖金）、个税（中国阶梯税率）、实发工资，用 `CSVPrinter` 写出 `payroll_YYYY_MM.csv`
- [ ] 1.3 [REFACTOR] 提取 `TaxCalculator`（个税阶梯计算）和 `BonusCalculator`（按部门/绩效等级匹配奖金规则）为独立类，消除 `PayrollProcessor` 中的重复逻辑，确保所有测试仍通过

## AC-S1：部门字段为空时给出明确错误提示

- [ ] 2.1 [RED] 编写测试：`employees.csv` 中某员工"部门"字段为空，断言工具不抛 `NullPointerException`，错误报告包含该员工行号和工号及"部门字段缺失，跳过该员工"提示，其余合法员工工资条正常生成
- [ ] 2.2 [GREEN] 在 `PayrollProcessor` 的员工解析循环中，检测部门字段为空时，记录行级错误（行号 + 工号 + 提示文本）并跳过该员工，不影响后续行处理
- [ ] 2.3 [REFACTOR] 提取 `ErrorReporter` 类，统一管理行级错误的收集和格式化输出，替换 `PayrollProcessor` 中的内联错误处理逻辑

## AC-S2：CSV 缺少 header 行时给出明确错误并终止

- [ ] 3.1 [RED] 编写测试：`employees.csv` 首行直接是数据（无列名），断言工具输出"CSV 文件缺少 header 行，请检查文件格式"，不生成任何输出文件，退出码非 0，不抛 `IllegalStateException`
- [ ] 3.2 [GREEN] 在 `CsvInputValidator` 中，解析 CSV 后检查预期列名（如"工号"、"姓名"、"基本工资"等）是否存在；若缺失，输出错误信息，终止处理，以退出码非 0 退出，不写任何输出文件
- [ ] 3.3 [REFACTOR] 将 header 校验逻辑抽象为 `requiredHeaders` 列表配置，使 `CsvInputValidator` 可复用于不同 CSV 文件的 header 校验，消除硬编码列名重复

## AC-S3：CSV 重复列名时发出警告

- [ ] 4.1 [RED] 编写测试：`employees.csv` 中存在两列均命名为"备注"，断言工具输出包含"检测到重复列名：备注"的警告信息，不静默丢失数据，不崩溃
- [ ] 4.2 [GREEN] 在 `CsvInputValidator` 的 header 解析阶段，遍历列名列表，用 `LinkedHashMap` 统计各列名出现次数，对出现次数 > 1 的列名输出警告，记录受影响列信息
- [ ] 4.3 [REFACTOR] 将重复列名检测逻辑提取为 `CsvInputValidator` 的独立私有方法 `detectDuplicateHeaders()`，复用于所有输入文件的校验流程

## AC-S4：工资字段包含非数字内容时给出行级错误

- [ ] 5.1 [RED] 编写测试：`employees.csv` 某行"基本工资"字段值为"N/A"或空字符串，断言工具不抛 `NumberFormatException`，错误报告标记该行号和工号及"基本工资字段格式无效"，其余合法行工资条正常生成
- [ ] 5.2 [GREEN] 在员工记录解析时，用 `try-catch` 捕获 `NumberFormatException`（或预先用正则验证），捕获后通过 `ErrorReporter` 记录行级错误（行号 + 工号 + "基本工资字段格式无效"）并跳过该行
- [ ] 5.3 [REFACTOR] 提取通用 `NumericFieldParser.parse(String value, String fieldName, long lineNumber, String employeeId)` 工具方法，统一处理所有数值字段的解析和错误记录，消除重复的 try-catch 逻辑

## AC-S5：输入文件不存在时给出清晰提示并退出

- [ ] 6.1 [RED] 编写测试：工具启动时指定的 `employees.csv` 路径不存在，断言工具输出"输入文件未找到：{文件路径}，请确认文件路径后重试"，不生成任何输出文件，退出码非 0
- [ ] 6.2 [GREEN] 在 `CsvInputValidator` 的文件级校验中，用 `Files.exists()` 检测输入文件是否存在；若不存在，输出包含文件路径的提示信息，终止处理，以退出码非 0 退出，不写任何输出文件
- [ ] 6.3 [REFACTOR] 将文件存在性检查、header 校验、重复列名检测统一整合为 `CsvInputValidator.validate()` 方法，在 `PayrollProcessor` 启动前统一调用，形成完整的前置校验流水线
