## Me:

```
/openspec-apply-change payroll-csv-processor

请按照 tasks.md 中的任务清单，用严格的 TDD red-green-refactor 节奏实现 payroll-csv-processor。

## 执行规则

**RED 阶段**（每个 RED 任务）：
1. 仅写测试代码，不写任何生产代码
2. 运行 mvn test -pl payroll-csv-processor 确认测试编译失败或运行失败（红灯）
3. 展示失败信息，确认是预期失败后进入 GREEN

**GREEN 阶段**（每个 GREEN 任务）：
1. 写最少的生产代码让上一步的测试通过
2. 不超出测试要求的范围（不做"聪明的"预实现）
3. 运行 mvn test -pl payroll-csv-processor 确认测试通过（绿灯）
4. 展示通过信息后进入 REFACTOR

**REFACTOR 阶段**（每个 REFACTOR 任务）：
1. 在测试保持绿灯的前提下重构生产代码（命名、提取方法、消除重复）
2. 运行 mvn test -pl payroll-csv-processor 确认重构后测试仍绿
3. 如无需重构则说明理由，直接进入下一个 RED

## 任务执行顺序

严格按 tasks.md 顺序执行，每个任务完成后标记为 done。

## 测试文件约定

- 测试类放在 payroll-csv-processor/src/test/java/com/example/payroll/
- 测试 CSV 文件使用 JUnit 5 的 @TempDir 动态生成，不依赖 src/test/resources 中的固定文件
- 每个测试方法覆盖一个验收条件（AC-HP-01、AC-SP-01、AC-SP-02、AC-SP-03）

## 生产代码约定

- 生产代码放在 payroll-csv-processor/src/main/java/com/example/payroll/
- 使用 commons-csv 的 CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build() 读取 CSV
- 使用 CSVPrinter 写出 CSV
- 个税计算按中国现行 7 档累进税率，起征点 5000 元/月
- 所有金额用 BigDecimal 计算，HALF_UP 舍入，保留 2 位小数

## 完成标准

所有任务执行完毕后，运行以下命令确认全部通过：
mvn test -pl payroll-csv-processor

然后输出运行摘要：共完成多少个测试、覆盖哪些验收条件。

```