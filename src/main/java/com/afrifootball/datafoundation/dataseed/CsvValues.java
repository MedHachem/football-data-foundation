package com.afrifootball.datafoundation.dataseed;

import java.time.LocalDate;

import org.apache.commons.csv.CSVRecord;
import org.springframework.util.StringUtils;

/** Null-safe accessors for the generator's CSV convention: empty string means NULL. */
final class CsvValues {

    private CsvValues() {
    }

    static String str(CSVRecord record, String column) {
        String value = record.get(column);
        return StringUtils.hasText(value) ? value : null;
    }

    static Integer intVal(CSVRecord record, String column) {
        String value = str(record, column);
        return value == null ? null : Integer.valueOf(value);
    }

    static LocalDate dateVal(CSVRecord record, String column) {
        String value = str(record, column);
        return value == null ? null : LocalDate.parse(value);
    }

    static boolean boolVal(CSVRecord record, String column) {
        return Boolean.parseBoolean(record.get(column));
    }
}
