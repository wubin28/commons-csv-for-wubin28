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

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Validates CSV input files before payroll processing:
 * - File existence check
 * - Required header presence check
 * - Duplicate header detection
 */
public class CsvInputValidator {

    static final List<String> REQUIRED_EMPLOYEE_HEADERS =
            Arrays.asList("工号", "姓名", "部门", "基本工资", "绩效等级", "入职日期");

    /**
     * Validates that the given file exists.
     */
    public CsvValidationResult validateFileExists(Path file) {
        if (!Files.exists(file)) {
            return CsvValidationResult.error(
                    "输入文件未找到：" + file.toAbsolutePath() + "，请确认文件路径后重试");
        }
        return CsvValidationResult.ok();
    }

    /**
     * Validates that employees.csv has the required header row.
     * If header is missing, the first data row would have been parsed as header,
     * so we detect this by checking that all required column names are present.
     */
    public CsvValidationResult validateEmployeesHeader(Path file) throws IOException {
        return validateRequiredHeaders(file, REQUIRED_EMPLOYEE_HEADERS);
    }

    /**
     * Validates required headers exist in the given CSV file.
     */
    public CsvValidationResult validateRequiredHeaders(Path file, List<String> requiredHeaders)
            throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreEmptyLines(true)
                .build();

        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8);
             CSVParser parser = format.parse(reader)) {
            Map<String, Integer> headerMap = parser.getHeaderMap();
            if (headerMap == null) {
                return CsvValidationResult.error("CSV 文件缺少 header 行，请检查文件格式");
            }
            for (String required : requiredHeaders) {
                if (!headerMap.containsKey(required)) {
                    return CsvValidationResult.error("CSV 文件缺少 header 行，请检查文件格式");
                }
            }
        }
        return CsvValidationResult.ok();
    }

    /**
     * Detects duplicate column names in the CSV file header row.
     */
    public CsvValidationResult detectDuplicateHeaders(Path file) throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        if (lines.isEmpty()) {
            return CsvValidationResult.ok();
        }
        String headerLine = lines.get(0);
        String[] columns = headerLine.split(",", -1);

        Map<String, Integer> countMap = new LinkedHashMap<>();
        for (String col : columns) {
            String trimmed = col.trim();
            countMap.put(trimmed, countMap.getOrDefault(trimmed, 0) + 1);
        }

        StringBuilder duplicates = new StringBuilder();
        for (Map.Entry<String, Integer> entry : countMap.entrySet()) {
            if (entry.getValue() > 1) {
                if (duplicates.length() > 0) {
                    duplicates.append(", ");
                }
                duplicates.append(entry.getKey());
            }
        }

        if (duplicates.length() > 0) {
            return CsvValidationResult.error(
                    "检测到重复列名：" + duplicates + "，可能导致数据读取不完整");
        }
        return CsvValidationResult.ok();
    }

    /**
     * Runs all validations for the employees file in sequence.
     * Returns first error found, or ok if all pass.
     */
    public CsvValidationResult validate(Path employeesFile, Path bonusRulesFile, Path attendanceFile)
            throws IOException {
        CsvValidationResult result;

        result = validateFileExists(employeesFile);
        if (!result.isValid()) return result;

        result = validateFileExists(bonusRulesFile);
        if (!result.isValid()) return result;

        result = validateFileExists(attendanceFile);
        if (!result.isValid()) return result;

        result = validateEmployeesHeader(employeesFile);
        if (!result.isValid()) return result;

        result = detectDuplicateHeaders(employeesFile);
        if (!result.isValid()) return result;

        return CsvValidationResult.ok();
    }
}
