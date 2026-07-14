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

public final class ParseExcelCsvUnknownHeaderMain {

    private ParseExcelCsvUnknownHeaderMain() {
    }

    public static void main(final String[] args) throws Exception {
        final boolean allowUnknownHeaders = Boolean.parseBoolean(args[1]);
        final CSVHeaderSchema schema = new CSVHeaderSchema(Arrays.asList("Last Name", "First Name", "Department"), allowUnknownHeaders, true);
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
        } catch (final IllegalArgumentException exception) {
            if (allowUnknownHeaders || !exception.getMessage().contains("Office") || records != 0) {
                throw exception;
            }
            System.out.println("unknown-header=Office;records=0");
            return;
        }
        if (!allowUnknownHeaders) {
            throw new IllegalStateException("Expected Office to be rejected");
        }
        if (records != 4) {
            throw new IllegalStateException("Expected four records but got " + records);
        }
        System.out.println("records=" + records);
    }
}
