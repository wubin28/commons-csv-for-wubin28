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

/**
 * AC-S3: DuplicateHeaderTest - CSV 中出现重复列名时，工具警告用户
 */
class DuplicateHeaderTest {

    @Test
    void givenCsvWithDuplicateColumnName_whenDetect_thenWarningContainsDuplicateName(@TempDir Path tempDir)
            throws IOException {
        // employees.csv with duplicate column "备注"
        Path employeesFile = tempDir.resolve("employees.csv");
        Files.write(employeesFile,
                "工号,姓名,部门,基本工资,绩效等级,入职日期,备注,备注\nE001,张三,技术部,10000,A,2020-01-01,ok,extra\n"
                        .getBytes(StandardCharsets.UTF_8));

        CsvInputValidator validator = new CsvInputValidator();
        CsvValidationResult result = validator.detectDuplicateHeaders(employeesFile);

        assertThat(result.isValid()).isFalse();
        assertThat(result.getErrorMessage())
                .contains("检测到重复列名：备注")
                .contains("可能导致数据读取不完整");
    }
}
