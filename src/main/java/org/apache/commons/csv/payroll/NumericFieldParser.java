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

import java.math.BigDecimal;

/**
 * Utility for parsing numeric fields from CSV records with error reporting.
 */
public class NumericFieldParser {

    /**
     * Parses a numeric string value to BigDecimal.
     * On failure, reports an error via the ErrorReporter and returns null.
     *
     * @param value       raw string value from CSV
     * @param fieldName   field name for error messages (e.g. "基本工资")
     * @param lineNumber  CSV record line number for error reporting
     * @param employeeId  employee ID for error reporting
     * @param reporter    error reporter to record failures
     * @return parsed BigDecimal, or null if parsing failed
     */
    public static BigDecimal parse(String value, String fieldName,
                                   long lineNumber, String employeeId,
                                   ErrorReporter reporter) {
        if (value == null || value.trim().isEmpty()) {
            reporter.reportCustom(String.format("第%d行 工号[%s]：%s字段格式无效", lineNumber, employeeId, fieldName));
            return null;
        }
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException e) {
            reporter.reportCustom(String.format("第%d行 工号[%s]：%s字段格式无效", lineNumber, employeeId, fieldName));
            return null;
        }
    }
}
