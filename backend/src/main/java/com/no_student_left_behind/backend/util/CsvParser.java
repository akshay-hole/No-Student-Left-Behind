package com.no_student_left_behind.backend.util;

import java.util.ArrayList;
import java.util.List;

/**
 * Small RFC 4180 style CSV parser shared by the CSV imports (question bank, students):
 * comma separated, double-quoted fields may contain commas, quotes ("" = one quote) and line
 * breaks. A leading byte-order mark is ignored and blank lines are skipped. Each {@link Row}
 * records the 1-based line number it starts on, for error messages.
 */
public final class CsvParser {

    private CsvParser() {}

    public record Row(int line, List<String> cells) {
        /** Cell at {@code index}, or null when the row is shorter. */
        public String cell(int index) {
            return index >= 0 && index < cells.size() ? cells.get(index) : null;
        }
    }

    public static List<Row> parse(String text) {
        List<Row> rows = new ArrayList<>();
        if (text == null) return rows;
        String s = text.startsWith("\uFEFF") ? text.substring(1) : text;

        List<String> fields = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean inQuotes = false;
        int line = 1;
        int rowStartLine = 1;

        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < s.length() && s.charAt(i + 1) == '"') {
                        cell.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    if (c == '\n') line++;
                    cell.append(c);
                }
                continue;
            }
            if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(cell.toString());
                cell.setLength(0);
            } else if (c == '\r') {
                // handled with the following \n (or ignored if alone)
            } else if (c == '\n') {
                fields.add(cell.toString());
                cell.setLength(0);
                addRow(rows, fields, rowStartLine);
                fields = new ArrayList<>();
                line++;
                rowStartLine = line;
            } else {
                cell.append(c);
            }
        }
        fields.add(cell.toString());
        addRow(rows, fields, rowStartLine);
        return rows;
    }

    private static void addRow(List<Row> rows, List<String> fields, int line) {
        boolean blank = fields.stream().allMatch(f -> f == null || f.isBlank());
        if (!blank) rows.add(new Row(line, List.copyOf(fields)));
    }
}
