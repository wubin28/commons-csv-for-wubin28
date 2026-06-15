package com.example.payroll;

public class MissingColumnException extends RuntimeException {
    private final String fileName;
    private final String columnName;

    public MissingColumnException(String fileName, String columnName) {
        super("Missing required column '" + columnName + "' in file: " + fileName);
        this.fileName = fileName;
        this.columnName = columnName;
    }

    public String getFileName() { return fileName; }
    public String getColumnName() { return columnName; }
}
