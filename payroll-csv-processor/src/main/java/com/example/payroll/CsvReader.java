package com.example.payroll;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CsvReader {

    private static final Logger log = LoggerFactory.getLogger(CsvReader.class);

    static final class ColumnNames {
        static final String EMPLOYEE_ID = "employee_id";
        static final String NAME = "name";
        static final String DEPARTMENT = "department";
        static final String BASE_SALARY = "base_salary";
        static final String PERFORMANCE_GRADE = "performance_grade";
        static final String HIRE_DATE = "hire_date";
        static final String BONUS_RATIO = "bonus_ratio";
        static final String DAYS_WORKED = "days_worked";
        static final String DAYS_ON_LEAVE = "days_on_leave";
    }

    private CSVParser openParser(Path path, CSVFormat format) throws IOException {
        return CSVParser.parse(path, StandardCharsets.UTF_8, format);
    }

    public List<Employee> readEmployees(Path path) throws IOException {
        return readEmployees(path, null);
    }

    public List<Employee> readEmployees(Path path, ProcessingSummary summary) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .build();

        List<Employee> result = new ArrayList<>();
        try (CSVParser parser = openParser(path, format)) {
            Map<String, Integer> headers = parser.getHeaderMap();
            if (!headers.containsKey(ColumnNames.BASE_SALARY)) {
                throw new MissingColumnException(path.getFileName().toString(), ColumnNames.BASE_SALARY);
            }
            for (CSVRecord record : parser) {
                try {
                    String employeeId = record.get(ColumnNames.EMPLOYEE_ID);
                    String name = record.get(ColumnNames.NAME);
                    String department = record.get(ColumnNames.DEPARTMENT);
                    BigDecimal baseSalary = new BigDecimal(record.get(ColumnNames.BASE_SALARY));
                    String grade = headers.containsKey(ColumnNames.PERFORMANCE_GRADE)
                            ? record.get(ColumnNames.PERFORMANCE_GRADE) : "";
                    String hireDate = headers.containsKey(ColumnNames.HIRE_DATE)
                            ? record.get(ColumnNames.HIRE_DATE) : "";
                    result.add(new Employee(employeeId, name, department, baseSalary, grade, hireDate));
                } catch (NumberFormatException e) {
                    String rawValue = record.get(ColumnNames.BASE_SALARY);
                    String msg = String.format("Skipping row %d in %s: invalid %s='%s'",
                            record.getRecordNumber(), path.getFileName(), ColumnNames.BASE_SALARY, rawValue);
                    log.warn(msg);
                    if (summary != null) {
                        summary.incrementSkipped();
                        summary.addWarning(msg);
                    }
                }
            }
        }
        return result;
    }

    public Map<String, BigDecimal> readBonusRules(Path path) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .build();

        Map<String, BigDecimal> result = new HashMap<>();
        try (CSVParser parser = openParser(path, format)) {
            Map<String, Integer> headers = parser.getHeaderMap();
            if (!headers.containsKey(ColumnNames.BONUS_RATIO)) {
                throw new MissingColumnException(path.getFileName().toString(), ColumnNames.BONUS_RATIO);
            }
            for (CSVRecord record : parser) {
                String key = record.get(ColumnNames.DEPARTMENT) + "|" + record.get(ColumnNames.PERFORMANCE_GRADE);
                BigDecimal ratio = new BigDecimal(record.get(ColumnNames.BONUS_RATIO));
                result.put(key, ratio);
            }
        }
        return result;
    }

    public Map<String, AttendanceRecord> readAttendance(Path path) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .build();

        Map<String, AttendanceRecord> result = new HashMap<>();
        try (CSVParser parser = openParser(path, format)) {
            Map<String, Integer> headers = parser.getHeaderMap();
            if (!headers.containsKey(ColumnNames.DAYS_WORKED)) {
                throw new MissingColumnException(path.getFileName().toString(), ColumnNames.DAYS_WORKED);
            }
            for (CSVRecord record : parser) {
                String empId = record.get(ColumnNames.EMPLOYEE_ID);
                BigDecimal daysWorked = new BigDecimal(record.get(ColumnNames.DAYS_WORKED));
                BigDecimal daysOnLeave = new BigDecimal(record.get(ColumnNames.DAYS_ON_LEAVE));
                result.put(empId, new AttendanceRecord(empId, daysWorked, daysOnLeave));
            }
        }
        return result;
    }
}
