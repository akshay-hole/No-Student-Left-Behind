package com.no_student_left_behind.backend;

import com.no_student_left_behind.backend.dto.QuestionBankRequest;
import com.no_student_left_behind.backend.entity.SyllabusTopic;
import com.no_student_left_behind.backend.service.QuestionBankService;
import com.no_student_left_behind.backend.service.QuestionBankRules;
import com.no_student_left_behind.backend.service.QuestionBankRules.CsvRow;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Pure unit tests for question validation and CSV parsing (no Spring, no database). */
class QuestionBankRulesTest {

    private static QuestionBankRequest.QuestionBankRequestBuilder valid() {
        return QuestionBankRequest.builder()
                .topicId(7L)
                .questionText("  What does a TLB cache?  ")
                .optionA("Disk blocks").optionB("Address translations").optionC("Interrupts").optionD("Sockets")
                .correctOption(" b ")
                .explanation("  ")
                .difficulty(null);
    }

    @Test
    void normalizeTrimsAndDefaults() {
        QuestionBankRequest r = QuestionBankRules.normalize(valid().build());
        assertEquals("What does a TLB cache?", r.getQuestionText());
        assertEquals("B", r.getCorrectOption());
        assertEquals("MEDIUM", r.getDifficulty());
        assertNull(r.getExplanation());
        assertTrue(QuestionBankRules.validate(r).isEmpty());
    }

    @Test
    void rejectsMissingTopicTextOptionsAndBadAnswer() {
        QuestionBankRequest r = QuestionBankRules.normalize(valid()
                .topicId(null).questionText(" ").optionC("").correctOption("E").difficulty("legendary").build());
        List<String> errors = QuestionBankRules.validate(r);
        assertTrue(errors.stream().anyMatch(e -> e.contains("topic")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("Question text")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("Option C")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("A, B, C or D")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("Difficulty")));
    }

    @Test
    void rejectsDuplicateOptionsIgnoringCaseAndSpaces() {
        QuestionBankRequest r = QuestionBankRules.normalize(valid().optionD("address   TRANSLATIONS").build());
        assertTrue(QuestionBankRules.validate(r).stream().anyMatch(e -> e.contains("Option D repeats")));
    }

    @Test
    void rejectsOverlongText() {
        QuestionBankRequest r = QuestionBankRules.normalize(valid().questionText("x".repeat(2001)).build());
        assertFalse(QuestionBankRules.validate(r).isEmpty());
    }

    @Test
    void canonicalIgnoresCaseAndWhitespace() {
        assertEquals(QuestionBankRules.canonical("What  is\tPaging?"), QuestionBankRules.canonical(" what is paging? "));
    }

    @Test
    void yearCodeFromSemester() {
        assertEquals("FE", QuestionBankRules.yearCodeForSemester(1));
        assertEquals("SE", QuestionBankRules.yearCodeForSemester(4));
        assertEquals("TE", QuestionBankRules.yearCodeForSemester(5));
        assertEquals("BE", QuestionBankRules.yearCodeForSemester(8));
        assertNull(QuestionBankRules.yearCodeForSemester(9));
        assertNull(QuestionBankRules.yearCodeForSemester(null));
    }

    @Test
    void csvTopicResolvesByUnitNumberOrExactTitle() {
        SyllabusTopic u1 = SyllabusTopic.builder().id(1L).unitNumber(1).title("Process Scheduling").build();
        SyllabusTopic u2 = SyllabusTopic.builder().id(2L).unitNumber(2).title("Virtual Memory").build();
        List<SyllabusTopic> topics = List.of(u1, u2);
        assertSame(u2, QuestionBankService.resolveTopic(topics, "2"));
        assertSame(u2, QuestionBankService.resolveTopic(topics, "Unit 2"));
        assertSame(u1, QuestionBankService.resolveTopic(topics, "  process   scheduling "));
        assertNull(QuestionBankService.resolveTopic(topics, "Paging"));
        assertNull(QuestionBankService.resolveTopic(topics, "9"));
        assertNull(QuestionBankService.resolveTopic(topics, " "));
    }

    // ------------------------------------------------------------------ CSV

    @Test
    void parsesQuotedCommasQuotesAndLineBreaks() {
        String csv = "topic,question,option_a,option_b,option_c,option_d,correct,explanation,difficulty\r\n"
                + "1,\"Which is true, generally?\",A1,\"He said \"\"hi\"\"\",C1,D1,B,\"line one\nline two\",EASY\r\n"
                + "\r\n"
                + "Unit 2,Plain question,a,b,c,d,a,,\n";
        List<CsvRow> rows = QuestionBankRules.parseCsv(csv);

        assertEquals(3, rows.size());
        assertTrue(QuestionBankRules.isHeader(rows.get(0)));

        CsvRow first = rows.get(1);
        assertEquals(2, first.line());
        assertEquals("Which is true, generally?", first.cells().get(1));
        assertEquals("He said \"hi\"", first.cells().get(3));
        assertEquals("line one\nline two", first.cells().get(7));

        CsvRow second = rows.get(2);
        assertEquals(5, second.line());
        QuestionBankRequest r = QuestionBankRules.toRequest(second, 3L);
        assertEquals("A", r.getCorrectOption());
        assertEquals("MEDIUM", r.getDifficulty());
        assertNull(r.getExplanation());
        assertTrue(QuestionBankRules.validate(r).isEmpty());
    }

    @Test
    void shortRowsBecomeValidationErrorsNotCrashes() {
        CsvRow row = QuestionBankRules.parseCsv("1,Only a question").get(0);
        QuestionBankRequest r = QuestionBankRules.toRequest(row, 1L);
        assertTrue(QuestionBankRules.validate(r).stream().anyMatch(e -> e.contains("Option A")));
    }

    @Test
    void stripsByteOrderMarkAndHandlesEmptyInput() {
        assertTrue(QuestionBankRules.isHeader(QuestionBankRules.parseCsv("﻿topic,question").get(0)));
        assertTrue(QuestionBankRules.parseCsv("").isEmpty());
        assertTrue(QuestionBankRules.parseCsv(null).isEmpty());
    }
}
