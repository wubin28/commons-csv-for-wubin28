## ADDED Requirements

### Requirement: 部门字段为空时给出明确错误提示
系统 SHALL 在员工部门字段为空时，不抛出 `NullPointerException`，而是在错误报告中记录该员工行号和工号，提示"部门字段缺失，跳过该员工"，其余合法员工正常处理。

#### Scenario: 部门字段为空的员工被跳过并记录错误
- **WHEN** `employees.csv` 中某员工的"部门"字段为空，运行工具
- **THEN** 工具不抛 NullPointerException，错误报告包含该员工行号和工号及"部门字段缺失，跳过该员工"提示，其余员工的工资条正常生成

### Requirement: CSV 缺少 header 行时给出明确错误并终止
系统 SHALL 在输入 CSV 缺少 header 行时，不抛出 `IllegalStateException`，而是提示"CSV 文件缺少 header 行，请检查文件格式"，终止处理，退出码非 0，不生成任何不完整的输出文件。

#### Scenario: 缺少 header 行时终止并提示
- **WHEN** `employees.csv` 首行直接是数据（无列名），工具尝试按列名读取字段
- **THEN** 工具输出"CSV 文件缺少 header 行，请检查文件格式"，不生成任何输出文件，退出码非 0

### Requirement: CSV 重复列名时发出警告
系统 SHALL 在解析 CSV 时检测重复列名，提示"检测到重复列名：{列名}，可能导致数据读取不完整"，并记录受影响的列信息，不静默丢失数据。

#### Scenario: 检测到重复列名时警告用户
- **WHEN** `employees.csv` 中存在两列均命名为"备注"
- **THEN** 工具输出包含"检测到重复列名：备注"的警告信息，记录受影响列，不静默丢失数据

### Requirement: 工资字段包含非数字内容时给出行级错误
系统 SHALL 在工资字段值为非数字（如"N/A"或空字符串）时，不抛出 `NumberFormatException`，而是在错误报告中记录该行号和工号，提示"基本工资字段格式无效"，其余合法行正常处理。

#### Scenario: 基本工资字段非数字时行级报错并继续
- **WHEN** `employees.csv` 某行"基本工资"字段值为"N/A"或空字符串
- **THEN** 工具不抛 NumberFormatException，错误报告标记该行号和工号及"基本工资字段格式无效"，其余合法行的工资条正常生成

### Requirement: 输入文件不存在时给出清晰提示并退出
系统 SHALL 在启动时检测到指定输入文件路径不存在时，输出"输入文件未找到：{文件路径}，请确认文件路径后重试"，不生成任何输出文件，退出码非 0。

#### Scenario: 输入文件路径不存在时提示并退出
- **WHEN** 工具启动时指定的 `employees.csv` 路径不存在
- **THEN** 工具输出"输入文件未找到：{文件路径}，请确认文件路径后重试"，不生成任何输出文件，退出码非 0
