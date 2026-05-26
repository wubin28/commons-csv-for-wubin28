package org.apache.commons.csv.payroll;

/**
 * Result of a CSV input validation check.
 */
public class CsvValidationResult {

    private final boolean valid;
    private final String errorMessage;

    private CsvValidationResult(boolean valid, String errorMessage) {
        this.valid = valid;
        this.errorMessage = errorMessage;
    }

    public static CsvValidationResult ok() {
        return new CsvValidationResult(true, null);
    }

    public static CsvValidationResult error(String message) {
        return new CsvValidationResult(false, message);
    }

    public boolean isValid() {
        return valid;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
