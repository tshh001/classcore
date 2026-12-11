package com.tshh.classCore.course.service.impl;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CsvRecordsTest {
    @Test
    void parsesQuotedCommasEscapedQuotesAndMultilineFields() {
        List<CsvRecords.Row> rows = CsvRecords.parse("account,name\r\n"
                + "student-1,\"Doe, Jane\"\r\n"
                + "student-2,\"said \"\"hello\"\"\"\r\n"
                + "student-3,\"first line\r\nsecond line\"");

        assertEquals(List.of("student-1", "Doe, Jane"), rows.get(1).fields());
        assertEquals(List.of("student-2", "said \"hello\""), rows.get(2).fields());
        assertEquals(List.of("student-3", "first line\nsecond line"), rows.get(3).fields());
        assertEquals(4, rows.get(3).lineNumber());
    }

    @Test
    void rejectsUnclosedQuotesAndCharactersAfterClosingQuote() {
        CsvRecords.CsvParseException unclosed =
                assertThrows(CsvRecords.CsvParseException.class, () -> CsvRecords.parse("a,\"unfinished"));
        assertEquals(1, unclosed.lineNumber());

        assertThrows(CsvRecords.CsvParseException.class, () -> CsvRecords.parse("a,\"quoted\"x"));
        assertThrows(CsvRecords.CsvParseException.class, () -> CsvRecords.parse("a,b\"c"));
    }
}
