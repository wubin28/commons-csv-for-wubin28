import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.apache.commons.io.input.BOMInputStream;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

public class ParseExcelCsvMain {

    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            System.err.println("Usage: java ParseExcelCsvMain <path/to/file.csv>");
            System.exit(1);
        }

        try (InputStream fis = Files.newInputStream(Paths.get(args[0]));
                BOMInputStream bomIn = BOMInputStream.builder().setInputStream(fis).get();
                Reader in = new InputStreamReader(bomIn, StandardCharsets.UTF_8);
                CSVParser parser = CSVFormat.EXCEL.builder()
                        .setHeader()
                        .setSkipHeaderRecord(true)
                        .get()
                        .parse(in)) {
            for (CSVRecord record : parser) {
                String lastName = record.get("Last Name");
                String firstName = record.get("First Name");
                System.out.println("Last Name: " + lastName + ", First Name: " + firstName);
            }
        }
    }
}