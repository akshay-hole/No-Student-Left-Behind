package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.util.CsvParser;

import java.security.SecureRandom;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * Pure rules for the bulk student import (FR-ADM-03): header mapping, per-row validation and
 * temporary password generation. No Spring, no database.
 */
public final class StudentImportRules {

    private StudentImportRules() {}

    public static final int MAX_ROWS = 500;
    public static final int MAX_CHARS = 500_000;
    public static final String TEMPLATE_HEADER =
            "first_name,last_name,email,roll_number,department,year,semester,division,admission_year";

    public enum Column { FIRST_NAME, LAST_NAME, EMAIL, ROLL_NUMBER, DEPARTMENT, YEAR, SEMESTER, DIVISION, ADMISSION_YEAR, USERNAME }

    public static final Set<Column> REQUIRED = EnumSet.of(
            Column.FIRST_NAME, Column.EMAIL, Column.ROLL_NUMBER, Column.DEPARTMENT, Column.YEAR, Column.SEMESTER);

    private static final Map<String, Column> HEADER_ALIASES = Map.ofEntries(
            Map.entry("firstname", Column.FIRST_NAME), Map.entry("first", Column.FIRST_NAME), Map.entry("givenname", Column.FIRST_NAME),
            Map.entry("lastname", Column.LAST_NAME), Map.entry("last", Column.LAST_NAME), Map.entry("surname", Column.LAST_NAME),
            Map.entry("email", Column.EMAIL), Map.entry("emailaddress", Column.EMAIL), Map.entry("emailid", Column.EMAIL),
            Map.entry("rollnumber", Column.ROLL_NUMBER), Map.entry("rollno", Column.ROLL_NUMBER), Map.entry("roll", Column.ROLL_NUMBER),
            Map.entry("department", Column.DEPARTMENT), Map.entry("dept", Column.DEPARTMENT), Map.entry("branch", Column.DEPARTMENT),
            Map.entry("year", Column.YEAR), Map.entry("yearcode", Column.YEAR), Map.entry("class", Column.YEAR),
            Map.entry("semester", Column.SEMESTER), Map.entry("sem", Column.SEMESTER),
            Map.entry("division", Column.DIVISION), Map.entry("div", Column.DIVISION),
            Map.entry("admissionyear", Column.ADMISSION_YEAR), Map.entry("admission", Column.ADMISSION_YEAR),
            Map.entry("username", Column.USERNAME), Map.entry("login", Column.USERNAME));

    private static final List<String> YEAR_CODES = List.of("FE", "SE", "TE", "BE");
    private static final Pattern NAME = Pattern.compile("^[\\p{L}][\\p{L}\\p{M} .'-]{0,49}$");
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern ROLL = Pattern.compile("^[A-Z0-9][A-Z0-9/_-]{2,29}$");
    private static final Pattern DIVISION = Pattern.compile("^[A-Z0-9]{1,3}$");
    private static final Pattern USERNAME = Pattern.compile("^[a-z0-9][a-z0-9._-]{2,49}$");

    /** A row after normalisation; {@code department} is the canonical department name when resolved. */
    public record StudentRow(int line, String firstName, String lastName, String email, String rollNumber,
                             String department, String yearCode, Integer semester, String division,
                             Integer admissionYear, Integer graduationYear, String username, List<String> errors) {
        public boolean valid() { return errors.isEmpty(); }
    }

    // ------------------------------------------------------------------ header

    /** Maps header cells to columns. Unknown headers are ignored; duplicates keep the first. */
    public static Map<Column, Integer> mapHeader(CsvParser.Row header) {
        Map<Column, Integer> map = new EnumMap<>(Column.class);
        for (int i = 0; i < header.cells().size(); i++) {
            String key = header.cells().get(i) == null ? "" : header.cells().get(i).toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
            Column c = HEADER_ALIASES.get(key);
            if (c != null) map.putIfAbsent(c, i);
        }
        return map;
    }

    public static List<String> missingColumns(Map<Column, Integer> header) {
        return REQUIRED.stream().filter(c -> !header.containsKey(c)).map(c -> c.name().toLowerCase(Locale.ROOT)).toList();
    }

    // ------------------------------------------------------------------ row

    /**
     * Validates one data row. {@code resolveDepartment} returns the canonical department name for
     * a cell (name or code), or null when unknown; {@code allowedDepartment} says whether the
     * caller may add students to it. Cross-row and database duplicates are checked by the caller.
     */
    public static StudentRow validateRow(CsvParser.Row row, Map<Column, Integer> header, int academicYearStart,
                                         Function<String, String> resolveDepartment,
                                         Function<String, Boolean> allowedDepartment) {
        List<String> errors = new ArrayList<>();

        String firstName = clean(cell(row, header, Column.FIRST_NAME));
        String lastName = clean(cell(row, header, Column.LAST_NAME));
        if (firstName == null) errors.add("First name is required.");
        else if (!NAME.matcher(firstName).matches()) errors.add("First name may only contain letters, spaces, . ' - (max 50).");
        if (lastName != null && !NAME.matcher(lastName).matches()) errors.add("Last name may only contain letters, spaces, . ' - (max 50).");

        String email = lower(cell(row, header, Column.EMAIL));
        if (email == null) errors.add("Email is required.");
        else if (email.length() > 100 || !EMAIL.matcher(email).matches()) errors.add("Email \"" + email + "\" is not valid.");

        String roll = upper(cell(row, header, Column.ROLL_NUMBER));
        if (roll == null) errors.add("Roll number is required.");
        else if (!ROLL.matcher(roll).matches()) errors.add("Roll number must be 3-30 letters/digits (/ _ - allowed).");

        String deptCell = clean(cell(row, header, Column.DEPARTMENT));
        String department = null;
        if (deptCell == null) {
            errors.add("Department is required.");
        } else {
            department = resolveDepartment.apply(deptCell);
            if (department == null) errors.add("Unknown department \"" + deptCell + "\". Use the department name or code.");
            else if (!Boolean.TRUE.equals(allowedDepartment.apply(department))) errors.add("You cannot add students to " + department + ".");
        }

        String yearCode = parseYear(cell(row, header, Column.YEAR));
        if (yearCode == null) errors.add("Year must be FE, SE, TE or BE (or 1-4).");

        Integer semester = parseInt(cell(row, header, Column.SEMESTER));
        if (semester == null || semester < 1 || semester > 8) {
            errors.add("Semester must be a number from 1 to 8.");
        } else if (yearCode != null && !semesterMatchesYear(yearCode, semester)) {
            int first = YEAR_CODES.indexOf(yearCode) * 2 + 1;
            errors.add(yearCode + " students are in semester " + first + " or " + (first + 1) + ", not " + semester + ".");
        }

        String division = upper(cell(row, header, Column.DIVISION));
        if (division == null) division = "A";
        else if (division.startsWith("DIV")) division = division.replaceFirst("^DIV(ISION)?\\.?\\s*", "");
        if (!DIVISION.matcher(division).matches()) errors.add("Division must be 1-3 letters/digits, e.g. A.");

        Integer graduationYear = yearCode == null ? null : academicYearStart + (4 - YEAR_CODES.indexOf(yearCode));
        Integer admissionYear;
        String admissionCell = clean(cell(row, header, Column.ADMISSION_YEAR));
        if (admissionCell == null) {
            admissionYear = yearCode == null ? null : academicYearStart - YEAR_CODES.indexOf(yearCode);
        } else {
            admissionYear = parseInt(admissionCell);
            if (admissionYear == null || admissionYear < academicYearStart - 8 || admissionYear > academicYearStart + 1) {
                errors.add("Admission year \"" + admissionCell + "\" is not plausible.");
            }
        }

        String usernameCell = lower(cell(row, header, Column.USERNAME));
        String username = usernameCell != null ? usernameCell : (roll == null ? null : roll.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "-"));
        if (username != null && !USERNAME.matcher(username).matches()) {
            errors.add("Username must be 3-50 characters: lowercase letters, digits, . _ -");
        }

        return new StudentRow(row.line(), firstName, lastName == null ? "" : lastName, email, roll, department, yearCode,
                semester, division, admissionYear, graduationYear, username, errors);
    }

    public static boolean semesterMatchesYear(String yearCode, int semester) {
        int idx = YEAR_CODES.indexOf(yearCode);
        return idx >= 0 && (semester == idx * 2 + 1 || semester == idx * 2 + 2);
    }

    /** FE/SE/TE/BE, 1-4, "First"/"Second"/"Third"/"Final"/"Fourth" (case-insensitive). */
    public static String parseYear(String raw) {
        String v = upper(raw);
        if (v == null) return null;
        v = v.replace(".", "").replace(" YEAR", "").trim();
        if (YEAR_CODES.contains(v)) return v;
        return switch (v) {
            case "1", "I", "FIRST", "1ST" -> "FE";
            case "2", "II", "SECOND", "2ND" -> "SE";
            case "3", "III", "THIRD", "3RD" -> "TE";
            case "4", "IV", "FOURTH", "FINAL", "4TH" -> "BE";
            default -> null;
        };
    }

    // ------------------------------------------------------------------ passwords

    private static final String PASSWORD_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    /** 10 characters without look-alikes (0/O, 1/l/I), always with upper, lower and a digit. */
    public static String temporaryPassword() {
        while (true) {
            StringBuilder sb = new StringBuilder(10);
            for (int i = 0; i < 10; i++) sb.append(PASSWORD_ALPHABET.charAt(RANDOM.nextInt(PASSWORD_ALPHABET.length())));
            String p = sb.toString();
            if (p.chars().anyMatch(Character::isUpperCase) && p.chars().anyMatch(Character::isLowerCase)
                    && p.chars().anyMatch(Character::isDigit)) {
                return p;
            }
        }
    }

    // ------------------------------------------------------------------ helpers

    private static String cell(CsvParser.Row row, Map<Column, Integer> header, Column c) {
        Integer i = header.get(c);
        return i == null ? null : row.cell(i);
    }

    private static String clean(String s) {
        if (s == null) return null;
        String t = s.trim().replaceAll("\\s+", " ");
        return t.isEmpty() ? null : t;
    }

    private static String lower(String s) {
        String t = clean(s);
        return t == null ? null : t.toLowerCase(Locale.ROOT);
    }

    private static String upper(String s) {
        String t = clean(s);
        return t == null ? null : t.toUpperCase(Locale.ROOT);
    }

    private static Integer parseInt(String s) {
        String t = clean(s);
        if (t == null) return null;
        try {
            return Integer.parseInt(t);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
