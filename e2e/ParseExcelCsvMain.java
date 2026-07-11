import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

public class ParseExcelCsvMain {

    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            System.err.println("Usage: java ParseExcelCsvMain <path/to/file.csv>");
            System.exit(1);
        }

        try (Reader in = new FileReader(args[0]);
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
