package org.apache.commons.csv.payroll;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Collects and formats row-level processing errors for payroll processing.
 */
public class ErrorReporter {

    private final List<String> errors = new ArrayList<>();

    public void reportMissingDepartment(long lineNumber, String employeeId) {
        errors.add(String.format("第%d行 工号[%s]：部门字段缺失，跳过该员工", lineNumber, employeeId));
    }

    public void reportInvalidSalary(long lineNumber, String employeeId) {
        errors.add(String.format("第%d行 工号[%s]：基本工资字段格式无效", lineNumber, employeeId));
    }

    public void reportCustom(String message) {
        errors.add(message);
    }

    public List<String> getErrors() {
        return Collections.unmodifiableList(errors);
    }

    public boolean hasErrors() {
        return !errors.isEmpty();
    }
}
