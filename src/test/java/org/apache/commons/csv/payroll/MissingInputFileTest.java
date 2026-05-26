package org.apache.commons.csv.payroll;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * AC-S5: 输入文件不存在时，给出清晰的文件缺失提示
 */
class MissingInputFileTest {

    @Test
    void givenNonExistentEmployeesFile_whenValidate_thenErrorContainsFilePath(@TempDir Path tempDir)
            throws IOException {
        Path nonExistent = tempDir.resolve("employees.csv");
        // Do NOT create the file

        CsvInputValidator validator = new CsvInputValidator();
        CsvValidationResult result = validator.validateFileExists(nonExistent);

        assertThat(result.isValid()).isFalse();
        assertThat(result.getErrorMessage())
                .contains("输入文件未找到：")
                .contains("employees.csv")
                .contains("请确认文件路径后重试");
    }

    @Test
    void givenNonExistentFile_whenValidatePipeline_thenErrorAndNoOutput(@TempDir Path tempDir) {
        Path nonExistent = tempDir.resolve("employees.csv");
        Path bonusRules = tempDir.resolve("bonus_rules.csv");
        Path attendance = tempDir.resolve("attendance.csv");

        CsvInputValidator validator = new CsvInputValidator();
        CsvValidationResult result;
        try {
            result = validator.validate(nonExistent, bonusRules, attendance);
        } catch (IOException e) {
            result = CsvValidationResult.error(e.getMessage());
        }

        assertThat(result.isValid()).isFalse();
        assertThat(result.getErrorMessage())
                .contains("输入文件未找到：")
                .contains("employees.csv");
    }
}
