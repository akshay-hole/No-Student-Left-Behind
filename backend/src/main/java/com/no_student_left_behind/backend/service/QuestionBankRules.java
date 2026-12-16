package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.util.CsvParser;
import com.no_student_left_behind.backend.dto.QuestionBankRequest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Pure validation and CSV parsing for the question bank (no Spring, no database),
 * so the rules can be unit-tested directly.
 */
public final class QuestionBankRules {

    private QuestionBankRules() {}

    public static final Set<String> DIFFICULTIES = Set.of("EASY", "MEDIUM", "HARD");
    public static final Set<String> OPTIONS = Set.of("A", "B", "C", "D");
    public static final int MAX_QUESTION_LENGTH = 2000;
    public static final int MAX_OPTION_LENGTH = 500;
    public static final int MAX_EXPLANATION_LENGTH = 2000;
    public static final int MAX_IMPORT_ROWS = 500;
    public static final int MAX_IMPORT_CHARS = 1_000_000;

    /** Column order of the import template. */
    public static final List<String> CSV_HEADER = List.of(
            "topic", "question", "option_a", "option_b", "option_c", "option_d", "correct", "explanation", "difficulty");

    /** Trims everything, upper-cases the answer letter and difficulty, defaults difficulty to MEDIUM. */
    public static QuestionBankRequest normalize(QuestionBankRequest r) {
        String difficulty = trim(r.getDifficulty());
        return QuestionBankRequest.builder()
                .topicId(r.getTopicId())
                .questionText(trim(r.getQuestionText()))
                .optionA(trim(r.getOptionA()))
                .optionB(trim(r.getOptionB()))
                .optionC(trim(r.getOptionC()))
                .optionD(trim(r.getOptionD()))
                .correctOption(upper(r.getCorrectOption()))
                .explanation(emptyToNull(trim(r.getExplanation())))
                .difficulty(difficulty == null || difficulty.isEmpty() ? "MEDIUM" : difficulty.toUpperCase(Locale.ROOT))
                .build();
    }

    /** Human-readable problems with a normalized request; empty when it can be saved. */
    public static List<String> validate(QuestionBankRequest r) {
        List<String> errors = new ArrayList<>();
        if (r.getTopicId() == null) errors.add("Choose the syllabus topic this question tests.");
        if (isBlank(r.getQuestionText())) {
            errors.add("Question text is required.");
        } else if (r.getQuestionText().length() > MAX_QUESTION_LENGTH) {
            errors.add("Question text must be at most " + MAX_QUESTION_LENGTH + " characters.");
        }

        String[] opts = {r.getOptionA(), r.getOptionB(), r.getOptionC(), r.getOptionD()};
        String[] labels = {"A", "B", "C", "D"};
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 4; i++) {
            if (isBlank(opts[i])) {
                errors.add("Option " + labels[i] + " is required.");
            } else if (opts[i].length() > MAX_OPTION_LENGTH) {
                errors.add("Option " + labels[i] + " must be at most " + MAX_OPTION_LENGTH + " characters.");
            } else if (!seen.add(canonical(opts[i]))) {
                errors.add("Option " + labels[i] + " repeats another option; all four must be different.");
            }
        }

        if (r.getCorrectOption() == null || !OPTIONS.contains(r.getCorrectOption())) {
            errors.add("Correct answer must be A, B, C or D.");
        }
        if (r.getDifficulty() == null || !DIFFICULTIES.contains(r.getDifficulty())) {
            errors.add("Difficulty must be EASY, MEDIUM or HARD.");
        }
        if (r.getExplanation() != null && r.getExplanation().length() > MAX_EXPLANATION_LENGTH) {
            errors.add("Explanation must be at most " + MAX_EXPLANATION_LENGTH + " characters.");
        }
        return errors;
    }

    /** Case- and whitespace-insensitive form used for duplicate detection. */
    public static String canonical(String s) {
        return s == null ? "" : s.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    /** FE/SE/TE/BE for semesters 1-8; null when unknown. */
    public static String yearCodeForSemester(Integer semester) {
        if (semester == null || semester < 1 || semester > 8) return null;
        return switch ((semester + 1) / 2) {
            case 1 -> "FE";
            case 2 -> "SE";
            case 3 -> "TE";
            default -> "BE";
        };
    }

    // ------------------------------------------------------------------------ CSV

    /** Parses CSV text (see {@link CsvParser}); each row keeps its 1-based starting line number. */
    public static List<CsvRow> parseCsv(String text) {
        return CsvParser.parse(text).stream().map(r -> new CsvRow(r.line(), r.cells())).toList();
    }

    /** True when the row is the template header (first cell "topic"). */
    public static boolean isHeader(CsvRow row) {
        return !row.cells().isEmpty() && "topic".equalsIgnoreCase(row.cells().get(0).trim());
    }

    /** Maps the template columns onto a request; the topic cell is resolved by the caller. */
    public static QuestionBankRequest toRequest(CsvRow row, Long topicId) {
        List<String> c = row.cells();
        return normalize(QuestionBankRequest.builder()
                .topicId(topicId)
                .questionText(cell(c, 1))
                .optionA(cell(c, 2))
                .optionB(cell(c, 3))
                .optionC(cell(c, 4))
                .optionD(cell(c, 5))
                .correctOption(cell(c, 6))
                .explanation(cell(c, 7))
                .difficulty(cell(c, 8))
                .build());
    }

    public static String cell(List<String> cells, int index) {
        return index < cells.size() ? cells.get(index) : null;
    }

    public record CsvRow(int line, List<String> cells) {}

    // -------------------------------------------------------------------- helpers

    private static String trim(String s) {
        return s == null ? null : s.trim();
    }

    private static String upper(String s) {
        return s == null ? null : s.trim().toUpperCase(Locale.ROOT);
    }

    private static String emptyToNull(String s) {
        return s == null || s.isEmpty() ? null : s;
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
