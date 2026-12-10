package com.no_student_left_behind.backend;

import com.no_student_left_behind.backend.service.AccountService;
import com.no_student_left_behind.backend.service.StudentImportRules;
import com.no_student_left_behind.backend.service.StudentImportRules.Column;
import com.no_student_left_behind.backend.service.StudentImportRules.StudentRow;
import com.no_student_left_behind.backend.util.CsvParser;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

/** Pure rules for the bulk student import: no Spring context, no database. */
class StudentImportRulesTest {

    private static final int AY = 2026; // academic year 2026-27

    private static final Function<String, String> DEPTS = cell -> switch (cell.toLowerCase()) {
        case "computer engineering", "comp" -> "Computer Engineering";
        case "mechanical engineering", "mech" -> "Mechanical Engineering";
        default -> null;
    };

    private static StudentRow row(String header, String line, Function<String, Boolean> allowed) {
        List<CsvParser.Row> rows = CsvParser.parse(header + "\n" + line);
        Map<Column, Integer> h = StudentImportRules.mapHeader(rows.get(0));
        return StudentImportRules.validateRow(rows.get(1), h, AY, DEPTS, allowed);
    }

    private static StudentRow row(String line) {
        return row(StudentImportRules.TEMPLATE_HEADER, line, d -> true);
    }

    @Test
    void headerAliasesAndOrderDoNotMatter() {
        Map<Column, Integer> h = StudentImportRules.mapHeader(CsvParser.parse(
                "Roll No,Email ID,First Name,Surname,Branch,Year,Sem,Div,Notes").get(0));
        assertEquals(0, h.get(Column.ROLL_NUMBER));
        assertEquals(1, h.get(Column.EMAIL));
        assertEquals(2, h.get(Column.FIRST_NAME));
        assertEquals(3, h.get(Column.LAST_NAME));
        assertEquals(4, h.get(Column.DEPARTMENT));
        assertEquals(6, h.get(Column.SEMESTER));
        assertEquals(7, h.get(Column.DIVISION));
        assertEquals(List.of(), StudentImportRules.missingColumns(h));
    }

    @Test
    void missingRequiredColumnsAreNamed() {
        Map<Column, Integer> h = StudentImportRules.mapHeader(CsvParser.parse("first_name,email,department").get(0));
        assertEquals(List.of("roll_number", "year", "semester"), StudentImportRules.missingColumns(h));
    }

    @Test
    void validRowIsNormalisedAndYearsAreDerived() {
        StudentRow r = row("  Asha ,Patil, Asha.Patil@College.EDU ,24cs1001,comp,te,5,div b,");
        assertTrue(r.valid(), r.errors().toString());
        assertEquals("Asha", r.firstName());
        assertEquals("asha.patil@college.edu", r.email());
        assertEquals("24CS1001", r.rollNumber());
        assertEquals("Computer Engineering", r.department());
        assertEquals("TE", r.yearCode());
        assertEquals("B", r.division());
        assertEquals(2024, r.admissionYear());   // TE in AY 2026-27 joined in 2024
        assertEquals(2028, r.graduationYear());
        assertEquals("24cs1001", r.username());
    }

    @Test
    void optionalColumnsHaveSafeDefaults() {
        StudentRow r = row("first_name,email,roll_number,department,year,semester", "Ravi,ravi@x.in,ME/24/7,mech,1,2", d -> true);
        assertTrue(r.valid(), r.errors().toString());
        assertEquals("", r.lastName());
        assertEquals("A", r.division());
        assertEquals("FE", r.yearCode());
        assertEquals("me-24-7", r.username());
        assertEquals(2026, r.admissionYear());
    }

    @Test
    void everyBadFieldIsReported() {
        StudentRow r = row("R2D2,,not-an-email,#1,Civil,fifth,9,ABCD,1990");
        assertFalse(r.valid());
        String all = String.join(" | ", r.errors());
        assertTrue(all.contains("First name"), all);
        assertTrue(all.contains("Email"), all);
        assertTrue(all.contains("Roll number"), all);
        assertTrue(all.contains("Unknown department \"Civil\""), all);
        assertTrue(all.contains("Year must be"), all);
        assertTrue(all.contains("Semester must be"), all);
        assertTrue(all.contains("Division"), all);
        assertTrue(all.contains("Admission year"), all);
    }

    @Test
    void semesterMustMatchYear() {
        StudentRow r = row("Asha,Patil,a@x.in,24CS1,comp,SE,5,A,");
        assertEquals(List.of("SE students are in semester 3 or 4, not 5."), r.errors());
        assertTrue(StudentImportRules.semesterMatchesYear("BE", 8));
        assertFalse(StudentImportRules.semesterMatchesYear("FE", 3));
    }

    @Test
    void deptAdminCannotImportIntoAnotherDepartment() {
        StudentRow r = row(StudentImportRules.TEMPLATE_HEADER, "Ravi,K,r@x.in,ME1,mech,FE,1,A,",
                d -> d.equals("Computer Engineering"));
        assertEquals(List.of("You cannot add students to Mechanical Engineering."), r.errors());
    }

    @Test
    void yearSpellings() {
        assertEquals("FE", StudentImportRules.parseYear("First Year"));
        assertEquals("SE", StudentImportRules.parseYear("S.E."));
        assertEquals("TE", StudentImportRules.parseYear("3"));
        assertEquals("BE", StudentImportRules.parseYear("final"));
        assertNull(StudentImportRules.parseYear("5"));
        assertNull(StudentImportRules.parseYear(null));
    }

    @Test
    void temporaryPasswordsAreStrongAndUnambiguous() {
        for (int i = 0; i < 200; i++) {
            String p = StudentImportRules.temporaryPassword();
            assertEquals(10, p.length());
            assertTrue(p.chars().anyMatch(Character::isUpperCase));
            assertTrue(p.chars().anyMatch(Character::isLowerCase));
            assertTrue(p.chars().anyMatch(Character::isDigit));
            assertTrue(p.chars().noneMatch(c -> "0O1lI".indexOf(c) >= 0), p);
            assertEquals(List.of(), AccountService.passwordProblems(p, "student"));
        }
    }

    @Test
    void passwordPolicy() {
        assertEquals(List.of(), AccountService.passwordProblems("Library42", "asha"));
        assertFalse(AccountService.passwordProblems("short1", "asha").isEmpty());
        assertFalse(AccountService.passwordProblems("onlyletters", "asha").isEmpty());
        assertFalse(AccountService.passwordProblems("asha2026x", "asha").isEmpty());
    }
}
