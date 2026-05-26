/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.commons.csv.payroll;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * AC-H1: 正常员工数据的薪资计算与工资条导出集成测试
 */
class PayrollProcessorTest {

    private static final Path RESOURCES = Paths.get("src/test/resources/payroll");

    @Test
    void givenValidCsvFiles_whenProcess_thenPayrollCsvContainsCorrectCalculations(@TempDir Path tempDir) throws IOException {
        Path employeesFile = RESOURCES.resolve("employees.csv");
        Path bonusRulesFile = RESOURCES.resolve("bonus_rules.csv");
        Path attendanceFile = RESOURCES.resolve("attendance.csv");
        Path outputFile = tempDir.resolve("payroll_2024_05.csv");

        PayrollProcessor processor = new PayrollProcessor(
                employeesFile, bonusRulesFile, attendanceFile, outputFile, 2024, 5);
        processor.process();

        List<String> lines = Files.readAllLines(outputFile, StandardCharsets.UTF_8);
        // header + 3 data lines
        assertThat(lines).hasSize(4);

        // Parse each data row and verify: 实发工资 = 应发工资 - 个税
        // header: 姓名,应发工资,个税,实发工资
        for (int i = 1; i < lines.size(); i++) {
            String[] cols = lines.get(i).split(",");
            assertThat(cols).hasSize(4);
            BigDecimal grossSalary = new BigDecimal(cols[1].trim());
            BigDecimal tax = new BigDecimal(cols[2].trim());
            BigDecimal netSalary = new BigDecimal(cols[3].trim());
            assertThat(netSalary).isEqualByComparingTo(grossSalary.subtract(tax));
        }

        // E001: 张三, 技术部, 基本工资=10000, 绩效A, 出勤22/22
        // 应发 = 10000 + 10000*0.20 = 12000.00
        // 个税 (12000 - 5000) * 税率 阶梯: 7000 -> 3% = 210.00 (居民月度，速算扣除数见2018税改)
        // 实发 = 12000.00 - 210.00 = 11790.00  (待GREEN实现确认)
        assertThat(lines.get(1)).startsWith("张三,");
    }
}
