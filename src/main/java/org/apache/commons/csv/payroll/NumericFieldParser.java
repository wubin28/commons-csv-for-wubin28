package org.apache.commons.csv.payroll;

import java.math.BigDecimal;

/**
 * Utility for parsing numeric fields from CSV records with error reporting.
 */
public class NumericFieldParser {

    private NumericFieldParser() {}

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
