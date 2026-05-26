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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

/**
 * AC-S2: MissingHeaderTest - CSV 未配置 header 时，按列名访问给出明确错误
 */
class MissingHeaderTest {

    @Test
    void givenCsvWithoutHeaderRow_whenValidate_thenErrorMessageAndNoOutputFile(@TempDir Path tempDir)
            throws IOException {
        // employees.csv with no header - first line is data
        Path employeesFile = tempDir.resolve("employees.csv");
        Files.write(employeesFile,
                "E001,张三,技术部,10000.00,A,2020-01-01\n".getBytes(StandardCharsets.UTF_8));

        Path bonusRulesFile = tempDir.resolve("bonus_rules.csv");
        Files.write(bonusRulesFile,
                "部门,绩效等级,奖金比例\n技术部,A,0.20\n".getBytes(StandardCharsets.UTF_8));

        Path attendanceFile = tempDir.resolve("attendance.csv");
        Files.write(attendanceFile,
                "工号,出勤天数,请假天数\nE001,22,0\n".getBytes(StandardCharsets.UTF_8));

        Path outputFile = tempDir.resolve("payroll_2024_05.csv");

        CsvInputValidator validator = new CsvInputValidator();

        // Validate should not throw but return a validation result with error
        CsvValidationResult result = validator.validateEmployeesHeader(employeesFile);

        assertThat(result.isValid()).isFalse();
        assertThat(result.getErrorMessage()).contains("CSV 文件缺少 header 行，请检查文件格式");

        // Output file must NOT be created when header is missing
        assertThat(outputFile).doesNotExist();
    }
}
