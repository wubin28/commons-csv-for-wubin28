package com.example.payroll;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.io.StringReader;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

public class CsvReader {

    /**
     * Parses {@code csvContent} using {@link CSVFormat#DEFAULT} (no header mapping) and
     * attempts to access a column by {@code columnName}.  Because no header was configured,
     * commons-csv throws {@link IllegalStateException}; this method wraps it as a
     * {@link CsvConfigurationException} with a user-readable message.
     */
    public static void readWithoutHeader(final String csvContent, final String columnName)
            throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT;
        try (CSVParser parser = format.parse(new StringReader(csvContent))) {
            for (final CSVRecord record : parser) {
                try {
                    record.get(columnName);
                } catch (IllegalStateException e) {
                    throw new CsvConfigurationException(
                            "CSV 格式配置错误：未启用表头映射，请在 CSVFormat 中调用 withHeader() 方法", e);
                }
            }
        }
    }

    /**
     * Reads the first row of {@code csvContent} and checks for duplicate column names.
     * Throws {@link DuplicateHeaderException} naming the first duplicate column found.
     */
    public static void detectDuplicateHeaders(final String csvContent) throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT;
        try (CSVParser parser = format.parse(new StringReader(csvContent))) {
            final Iterator<CSVRecord> iter = parser.iterator();
            if (iter.hasNext()) {
                final CSVRecord headerRow = iter.next();
                final Set<String> seen = new HashSet<>();
                for (final String header : headerRow) {
                    if (!seen.add(header)) {
                        throw new DuplicateHeaderException(
                                "CSV 文件解析失败：存在重复列名 '" + header + "'，请修正文件后重新上传");
                    }
                }
            }
        }
    }
}
