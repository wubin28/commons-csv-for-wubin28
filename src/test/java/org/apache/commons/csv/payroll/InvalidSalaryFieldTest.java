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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

/**
 * AC-S4: InvalidSalaryFieldTest - 工资金额字段包含非数字内容时，给出行级错误
 */
class InvalidSalaryFieldTest {

    @Test
    void givenEmployeeWithInvalidSalaryField_whenProcess_thenErrorReportedAndOthersProcessed(@TempDir Path tempDir)
            throws IOException {
        Path employeesFile = tempDir.resolve("employees.csv");
        Files.write(employeesFile,
                ("工号,姓名,部门,基本工资,绩效等级,入职日期\n"
                        + "E001,张三,技术部,N/A,A,2020-01-01\n"
                        + "E002,李四,技术部,8000.00,B,2019-06-15\n")
                        .getBytes(StandardCharsets.UTF_8));

        Path bonusRulesFile = tempDir.resolve("bonus_rules.csv");
        Files.write(bonusRulesFile,
                "部门,绩效等级,奖金比例\n技术部,B,0.10\n".getBytes(StandardCharsets.UTF_8));

        Path attendanceFile = tempDir.resolve("attendance.csv");
        Files.write(attendanceFile,
                "工号,出勤天数,请假天数\nE001,22,0\nE002,22,0\n".getBytes(StandardCharsets.UTF_8));

        Path outputFile = tempDir.resolve("payroll_2024_05.csv");

        PayrollProcessor processor = new PayrollProcessor(
                employeesFile, bonusRulesFile, attendanceFile, outputFile, 2024, 5);

        assertThatNoException().isThrownBy(processor::process);

        // Only E002 should appear (E001 skipped due to invalid salary)
        List<String> lines = Files.readAllLines(outputFile, StandardCharsets.UTF_8);
        assertThat(lines).hasSize(2); // header + 1 valid employee

        assertThat(processor.errors).hasSize(1);
        assertThat(processor.errors.get(0))
                .contains("E001")
                .contains("基本工资字段格式无效");
    }

    @Test
    void givenEmployeeWithEmptySalaryField_whenProcess_thenErrorReported(@TempDir Path tempDir)
            throws IOException {
        Path employeesFile = tempDir.resolve("employees.csv");
        Files.write(employeesFile,
                ("工号,姓名,部门,基本工资,绩效等级,入职日期\n"
                        + "E001,张三,技术部,,A,2020-01-01\n")
                        .getBytes(StandardCharsets.UTF_8));

        Path bonusRulesFile = tempDir.resolve("bonus_rules.csv");
        Files.write(bonusRulesFile, "部门,绩效等级,奖金比例\n".getBytes(StandardCharsets.UTF_8));

        Path attendanceFile = tempDir.resolve("attendance.csv");
        Files.write(attendanceFile, "工号,出勤天数,请假天数\nE001,22,0\n".getBytes(StandardCharsets.UTF_8));

        Path outputFile = tempDir.resolve("payroll_2024_05.csv");

        PayrollProcessor processor = new PayrollProcessor(
                employeesFile, bonusRulesFile, attendanceFile, outputFile, 2024, 5);

        assertThatNoException().isThrownBy(processor::process);

        assertThat(processor.errors).hasSize(1);
        assertThat(processor.errors.get(0))
                .contains("E001")
                .contains("基本工资字段格式无效");
    }
}
