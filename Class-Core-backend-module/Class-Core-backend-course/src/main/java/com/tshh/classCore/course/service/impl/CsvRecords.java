package com.tshh.classCore.course.service.impl;

import java.util.ArrayList;
import java.util.List;

final class CsvRecords {
    private CsvRecords() {
    }

    static List<Row> parse(String input) {
        List<Row> rows = new ArrayList<>();
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        boolean closedQuote = false;
        boolean rowStarted = false;
        int line = 1;
        int rowLine = 1;

        for (int index = 0; index < input.length(); index++) {
            char current = input.charAt(index);
            if (quoted) {
                if (current == '"') {
                    if (index + 1 < input.length() && input.charAt(index + 1) == '"') {
                        field.append('"');
                        index++;
                    } else {
                        quoted = false;
                        closedQuote = true;
                    }
                } else if (current == '\r' || current == '\n') {
                    if (current == '\r' && index + 1 < input.length() && input.charAt(index + 1) == '\n') {
                        index++;
                    }
                    field.append('\n');
                    line++;
                } else {
                    field.append(current);
                }
                rowStarted = true;
                continue;
            }

            if (closedQuote && current != ',' && current != '\r' && current != '\n') {
                throw new CsvParseException(line);
            }
            if (current == '"' && field.isEmpty() && !closedQuote) {
                quoted = true;
                rowStarted = true;
            } else if (current == ',' ) {
                fields.add(field.toString());
                field.setLength(0);
                closedQuote = false;
                rowStarted = true;
            } else if (current == '\r' || current == '\n') {
                if (current == '\r' && index + 1 < input.length() && input.charAt(index + 1) == '\n') {
                    index++;
                }
                fields.add(field.toString());
                rows.add(new Row(rowLine, List.copyOf(fields)));
                fields.clear();
                field.setLength(0);
                closedQuote = false;
                rowStarted = false;
                line++;
                rowLine = line;
            } else {
                if (current == '"') {
                    throw new CsvParseException(line);
                }
                field.append(current);
                rowStarted = true;
            }
        }

        if (quoted) {
            throw new CsvParseException(line);
        }
        if (rowStarted || !fields.isEmpty() || !field.isEmpty()) {
            fields.add(field.toString());
            rows.add(new Row(rowLine, List.copyOf(fields)));
        }
        return List.copyOf(rows);
    }

    record Row(int lineNumber, List<String> fields) {
    }

    static final class CsvParseException extends RuntimeException {
        private final int lineNumber;

        CsvParseException(int lineNumber) {
            super("Malformed CSV at line " + lineNumber);
            this.lineNumber = lineNumber;
        }

        int lineNumber() {
            return lineNumber;
        }
    }
}
