package com.example.payroll;

public class DuplicateHeaderException extends RuntimeException {

    public DuplicateHeaderException(final String message) {
        super(message);
    }
}
