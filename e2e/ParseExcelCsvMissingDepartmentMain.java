import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVHeaderSchema;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.commons.io.input.BOMInputStream;

public final class ParseExcelCsvMissingDepartmentMain {

    private ParseExcelCsvMissingDepartmentMain() {
    }

    public static void main(final String[] args) throws Exception {
        final CSVHeaderSchema schema = new CSVHeaderSchema(Arrays.asList("Last Name", "First Name", "Department"), false, true);
        final CSVFormat format = CSVFormat.EXCEL.builder().setHeader().setSkipHeaderRecord(true).setHeaderSchema(schema).get();
        int records = 0;
        try (InputStream input = Files.newInputStream(Paths.get(args[0]));
                BOMInputStream bomInput = BOMInputStream.builder().setInputStream(input).get();
                Reader reader = new InputStreamReader(bomInput, StandardCharsets.UTF_8)) {
            try (CSVParser parser = format.parse(reader)) {
                for (final CSVRecord record : parser) {
                    records++;
                }
            }
            throw new IllegalStateException("Expected Department to be missing");
        } catch (final IllegalArgumentException exception) {
            if (!exception.getMessage().contains("Department")) {
                throw exception;
            }
        }
        if (records != 0) {
            throw new IllegalStateException("Expected no records but got " + records);
        }
        System.out.println("missing=Department records=" + records);
    }
}
