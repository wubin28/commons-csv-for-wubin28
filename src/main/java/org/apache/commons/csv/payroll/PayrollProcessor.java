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

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

/**
 * Processes payroll data from three CSV input files and writes payroll_YYYY_MM.csv.
 */
public class PayrollProcessor {

    private final Path employeesFile;
    private final Path bonusRulesFile;
    private final Path attendanceFile;
    private final Path outputFile;
    private final int year;
    private final int month;

    private final ErrorReporter errorReporter = new ErrorReporter();

    // Expose errors list for backward-compatible test access
    public final List<String> errors = errorReporter.getErrors();

    public PayrollProcessor(Path employeesFile, Path bonusRulesFile, Path attendanceFile,
                            Path outputFile, int year, int month) {
        this.employeesFile = employeesFile;
        this.bonusRulesFile = bonusRulesFile;
        this.attendanceFile = attendanceFile;
        this.outputFile = outputFile;
        this.year = year;
        this.month = month;
    }

    public void process() throws IOException {
        Map<String, BigDecimal> bonusRateMap = loadBonusRules();
        Map<String, int[]> attendanceMap = loadAttendance();
        BonusCalculator bonusCalculator = new BonusCalculator(bonusRateMap);
        TaxCalculator taxCalculator = new TaxCalculator();

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreEmptyLines(true)
                .build();

        try (Reader reader = Files.newBufferedReader(employeesFile, StandardCharsets.UTF_8);
             CSVParser parser = format.parse(reader);
             Writer writer = Files.newBufferedWriter(outputFile, StandardCharsets.UTF_8);
             CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT)) {

            printer.printRecord("姓名", "应发工资", "个税", "实发工资");

            for (CSVRecord record : parser) {
                long lineNumber = record.getRecordNumber() + 1;

                String employeeId = record.get("工号").trim();
                String name = record.get("姓名").trim();
                String department = record.get("部门").trim();

                if (department.isEmpty()) {
                    errorReporter.reportMissingDepartment(lineNumber, employeeId);
                    continue;
                }

                BigDecimal basicSalary = NumericFieldParser.parse(
                        record.get("基本工资"), "基本工资", lineNumber, employeeId, errorReporter);
                if (basicSalary == null) {
                    continue;
                }

                String performanceLevel = record.get("绩效等级").trim();
                BigDecimal bonus = bonusCalculator.calculate(basicSalary, department, performanceLevel);

                // Attendance adjustment: grossBase = basicSalary * (attendance / total)
                int[] att = attendanceMap.get(employeeId);
                BigDecimal attendedDays = att != null ? new BigDecimal(att[0]) : BigDecimal.ZERO;
                BigDecimal totalDays = att != null ? new BigDecimal(att[0] + att[1]) : BigDecimal.ONE;
                BigDecimal attendanceRatio = totalDays.compareTo(BigDecimal.ZERO) == 0
                        ? BigDecimal.ONE
                        : attendedDays.divide(totalDays, 10, RoundingMode.HALF_UP);

                BigDecimal adjustedBase = basicSalary.multiply(attendanceRatio).setScale(2, RoundingMode.HALF_UP);
                BigDecimal grossSalary = adjustedBase.add(bonus).setScale(2, RoundingMode.HALF_UP);
                BigDecimal tax = taxCalculator.calculate(grossSalary);
                BigDecimal netSalary = grossSalary.subtract(tax).setScale(2, RoundingMode.HALF_UP);

                printer.printRecord(name, grossSalary, tax, netSalary);
            }
        }
    }

    private Map<String, BigDecimal> loadBonusRules() throws IOException {
        Map<String, BigDecimal> map = new HashMap<>();
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreEmptyLines(true)
                .build();
        try (Reader reader = Files.newBufferedReader(bonusRulesFile, StandardCharsets.UTF_8);
             CSVParser parser = format.parse(reader)) {
            for (CSVRecord r : parser) {
                String dept = r.get("部门").trim();
                String level = r.get("绩效等级").trim();
                BigDecimal rate = new BigDecimal(r.get("奖金比例").trim());
                map.put(dept + "|" + level, rate);
            }
        }
        return map;
    }

    private Map<String, int[]> loadAttendance() throws IOException {
        Map<String, int[]> map = new HashMap<>();
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreEmptyLines(true)
                .build();
        try (Reader reader = Files.newBufferedReader(attendanceFile, StandardCharsets.UTF_8);
             CSVParser parser = format.parse(reader)) {
            for (CSVRecord r : parser) {
                String eid = r.get("工号").trim();
                int attended = Integer.parseInt(r.get("出勤天数").trim());
                int leave = Integer.parseInt(r.get("请假天数").trim());
                map.put(eid, new int[]{attended, leave});
            }
        }
        return map;
    }
}
