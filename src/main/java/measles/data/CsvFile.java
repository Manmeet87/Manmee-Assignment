package measles.data;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A small CSV reader for the data pack: comma-separated, one header line,
 * no embedded commas. Keeps the line number of every row so that errors can
 * point at the exact line. Blank lines are skipped.
 */
final class CsvFile {

    /** One data row and the file line it came from. */
    static final class Row {
        final int line;
        final List<String> fields;

        Row(int line, List<String> fields) {
            this.line = line;
            this.fields = fields;
        }

        String get(int i) {
            return fields.get(i);
        }
    }

    private final String name;
    private final List<String> header;
    private final List<Row> rows;

    private CsvFile(String name, List<String> header, List<Row> rows) {
        this.name = name;
        this.header = header;
        this.rows = rows;
    }

    /**
     * Reads a whole file.
     *
     * @throws DataFileException if the file is missing, unreadable, not text, or empty
     */
    static CsvFile read(Path path) throws DataFileException {
        String name = path.getFileName().toString();
        if (!Files.exists(path)) {
            throw new DataFileException(name, 0, "file not found at " + path.toAbsolutePath());
        }
        if (Files.isDirectory(path)) {
            throw new DataFileException(name, 0, "is a directory, not a file");
        }
        List<String> header = null;
        List<Row> rows = new ArrayList<>();
        // try-with-resources closes the reader even if parsing throws
        try (BufferedReader in = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String text;
            int lineNo = 0;
            while ((text = in.readLine()) != null) {
                lineNo++;
                if (lineNo == 1 && text.startsWith("﻿")) {
                    text = text.substring(1); // byte-order mark from Excel
                }
                if (text.isBlank()) {
                    continue;
                }
                List<String> fields = split(text);
                if (header == null) {
                    header = fields;
                } else {
                    rows.add(new Row(lineNo, fields));
                }
            }
        } catch (NoSuchFileException e) {
            throw new DataFileException(name, "file not found", e);
        } catch (MalformedInputException e) {
            throw new DataFileException(name, "is not a UTF-8 text file", e);
        } catch (IOException e) {
            throw new DataFileException(name, "could not be read (" + e.getMessage() + ")", e);
        }
        if (header == null) {
            throw new DataFileException(name, 0, "file is empty");
        }
        if (rows.isEmpty()) {
            throw new DataFileException(name, 0, "has a header but no data rows");
        }
        return new CsvFile(name, Collections.unmodifiableList(header), Collections.unmodifiableList(rows));
    }

    private static List<String> split(String line) {
        String[] parts = line.split(",", -1);
        List<String> out = new ArrayList<>(parts.length);
        for (String p : parts) {
            String t = p.trim();
            if (t.length() >= 2 && t.startsWith("\"") && t.endsWith("\"")) {
                t = t.substring(1, t.length() - 1).trim();
            }
            out.add(t);
        }
        return out;
    }

    /**
     * Checks the header matches exactly (case-insensitive, trimmed).
     *
     * @throws DataFileException naming the expected header
     */
    void requireHeader(List<String> expected) throws DataFileException {
        boolean ok = header.size() == expected.size();
        for (int i = 0; ok && i < expected.size(); i++) {
            ok = header.get(i).equalsIgnoreCase(expected.get(i));
        }
        if (!ok) {
            throw new DataFileException(name, 1,
                    "header should be '" + String.join(",", expected) + "' but was '" + String.join(",", header) + "'");
        }
    }

    /** @throws DataFileException if the row does not have exactly n fields */
    void requireFieldCount(Row row, int n) throws DataFileException {
        if (row.fields.size() != n) {
            throw new DataFileException(name, row.line,
                    "expected " + n + " comma-separated values but found " + row.fields.size());
        }
    }

    /** Parses a whole number that must be zero or more. */
    int parseCount(Row row, int column, String what) throws DataFileException {
        String s = row.get(column);
        try {
            int v = Integer.parseInt(s);
            if (v < 0) {
                throw new DataFileException(name, row.line, what + " cannot be negative, was " + v);
            }
            return v;
        } catch (NumberFormatException e) {
            throw new DataFileException(name, row.line, what + " must be a whole number, not '" + s + "'");
        }
    }

    /** Parses a finite decimal number in [min, max]. */
    double parseDecimal(Row row, int column, String what, double min, double max) throws DataFileException {
        String s = row.get(column);
        double v;
        try {
            v = Double.parseDouble(s);
        } catch (NumberFormatException e) {
            throw new DataFileException(name, row.line, what + " must be a number, not '" + s + "'");
        }
        if (Double.isNaN(v) || Double.isInfinite(v) || v < min || v > max) {
            throw new DataFileException(name, row.line,
                    what + " must be between " + min + " and " + max + ", was " + s);
        }
        return v;
    }

    String name() {
        return name;
    }

    List<String> header() {
        return header;
    }

    List<Row> rows() {
        return rows;
    }
}
