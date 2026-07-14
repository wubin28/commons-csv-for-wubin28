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

public final class ParseExcelCsvHeaderOrderMain {

    private ParseExcelCsvHeaderOrderMain() {
    }

    public static void main(final String[] args) throws Exception {
        final boolean allowUnknownHeaders = Boolean.parseBoolean(args[1]);
        final boolean enforceHeaderOrder = Boolean.parseBoolean(args[2]);
        final boolean expectOrderViolation = Boolean.parseBoolean(args[3]);
        final CSVHeaderSchema schema = new CSVHeaderSchema(Arrays.asList("Last Name", "First Name", "Department"), allowUnknownHeaders,
                enforceHeaderOrder);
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
            if (!expectOrderViolation || !exception.getMessage().toLowerCase().contains("order") || records != 0) {
                throw exception;
            }
            System.out.println("header-order-violation;records=0");
            return;
        }
        if (expectOrderViolation) {
            throw new IllegalStateException("Expected a header order violation");
        }
        if (records != 4) {
            throw new IllegalStateException("Expected four records but got " + records);
        }
        System.out.println("records=" + records);
    }
}
