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
