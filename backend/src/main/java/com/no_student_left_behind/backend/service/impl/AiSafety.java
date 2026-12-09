package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.dto.AiCareerRecommendationDto;
import com.no_student_left_behind.backend.dto.AiDiagnosticResponse;
import com.no_student_left_behind.backend.dto.AiQuizQuestionDto;
import com.no_student_left_behind.backend.dto.AiStudyGuideResponse;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Guard rails around every LLM call.
 *
 * <ul>
 *   <li><b>Input</b>: free text that reaches a prompt is length-capped, stripped of control
 *       characters and redacted of personal identifiers (emails, phone numbers, long ID numbers).</li>
 *   <li><b>Output</b>: parsed AI JSON is checked against the structure the UI and the grading
 *       code rely on. Anything malformed is rejected so callers fall back to deterministic logic
 *       instead of storing or showing half-valid content.</li>
 * </ul>
 *
 * Pure static helpers so they can be unit-tested without Spring or a network.
 */
public final class AiSafety {

    private AiSafety() {}

    public static final int MAX_PROMPT_FIELD_LENGTH = 200;
    public static final int MAX_QUIZ_QUESTIONS = 15;

    private static final Pattern EMAIL = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    /** Phone numbers such as +91 98765 43210 or 987-654-3210. */
    private static final Pattern PHONE = Pattern.compile("\\+?\\d[\\d\\s-]{8,}\\d");
    /** Long digit runs (PRN / enrolment / Aadhaar style numbers). Short subject codes are kept. */
    private static final Pattern LONG_ID = Pattern.compile("\\b\\d{8,}\\b");
    private static final Pattern CONTROL = Pattern.compile("[\\p{Cntrl}&&[^\\n\\t]]");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    static final Set<String> DIAGNOSTIC_CATEGORIES = Set.of(
            "PREREQUISITE_GAP", "CONCEPTUAL_MISCONCEPTION", "SYNTAX_VS_LOGIC", "MATHEMATICAL_FORMULATION");
    static final Set<String> SEVERITIES = Set.of("HIGH", "MEDIUM", "LOW");
    static final Set<String> DIFFICULTIES = Set.of("EASY", "MEDIUM", "HARD");

    // ------------------------------------------------------------------ input

    /**
     * Makes caller-supplied text safe to embed in a prompt: removes control characters,
     * redacts personal identifiers, collapses whitespace, strips prompt-delimiter characters
     * and caps the length. Returns {@code fallback} for blank input.
     */
    public static String sanitizeForPrompt(String input, int maxLength, String fallback) {
        if (input == null || input.isBlank()) return fallback;
        String s = CONTROL.matcher(input).replaceAll(" ");
        s = EMAIL.matcher(s).replaceAll("[redacted-email]");
        s = PHONE.matcher(s).replaceAll("[redacted-number]");
        s = LONG_ID.matcher(s).replaceAll("[redacted-id]");
        // Our prompts fence user data with triple quotes / angle brackets; never let input close the fence.
        s = s.replace("\"\"\"", "\"").replace("<", "(").replace(">", ")").replace("`", "'");
        s = WHITESPACE.matcher(s).replaceAll(" ").trim();
        if (s.isEmpty()) return fallback;
        return s.length() <= maxLength ? s : s.substring(0, maxLength).trim();
    }

    public static String sanitizeForPrompt(String input, String fallback) {
        return sanitizeForPrompt(input, MAX_PROMPT_FIELD_LENGTH, fallback);
    }

    public static int clampQuestionCount(int requested) {
        if (requested <= 0) return 10;
        return Math.min(requested, MAX_QUIZ_QUESTIONS);
    }

    // ----------------------------------------------------------------- output

    /**
     * Keeps only well-formed multiple-choice questions: non-blank stem, exactly four distinct
     * non-blank options and a correct index inside 0..3. Difficulty is normalised; ids are
     * renumbered from 1. Returns at most {@code max} questions.
     */
    public static List<AiQuizQuestionDto> validateQuizQuestions(List<AiQuizQuestionDto> raw, int max) {
        List<AiQuizQuestionDto> valid = new ArrayList<>();
        if (raw == null) return valid;
        for (AiQuizQuestionDto q : raw) {
            if (valid.size() >= max) break;
            if (q == null || isBlank(q.getQuestion())) continue;
            List<String> options = q.getOptions();
            if (options == null || options.size() != 4) continue;
            Set<String> distinct = new HashSet<>();
            boolean optionsOk = true;
            for (String o : options) {
                if (isBlank(o) || o.length() > 500 || !distinct.add(o.trim().toLowerCase(Locale.ROOT))) {
                    optionsOk = false;
                    break;
                }
            }
            if (!optionsOk) continue;
            Integer idx = q.getCorrectIndex();
            if (idx == null || idx < 0 || idx > 3) continue;

            String difficulty = q.getDifficulty() == null ? "MEDIUM" : q.getDifficulty().trim().toUpperCase(Locale.ROOT);
            valid.add(AiQuizQuestionDto.builder()
                    .id(valid.size() + 1)
                    .question(cap(q.getQuestion().trim(), 1000))
                    .options(options.stream().map(String::trim).toList())
                    .correctIndex(idx)
                    .explanation(cap(q.getExplanation(), 1500))
                    .difficulty(DIFFICULTIES.contains(difficulty) ? difficulty : "MEDIUM")
                    .source(q.getSource())
                    .build());
        }
        return valid;
    }

    /** Accepts a diagnosis only when its category/severity are from the allowed vocabulary. */
    public static Optional<AiDiagnosticResponse> validateDiagnostic(AiDiagnosticResponse r) {
        if (r == null || isBlank(r.getRootCauseSummary()) || isBlank(r.getRecommendedAction())) return Optional.empty();
        String category = upper(r.getRootCauseCategory());
        String severity = upper(r.getSeverity());
        if (!DIAGNOSTIC_CATEGORIES.contains(category) || !SEVERITIES.contains(severity)) return Optional.empty();
        String prereq = r.getPrerequisiteSubject();
        if (isBlank(prereq) || "none".equalsIgnoreCase(prereq.trim())) prereq = null;
        return Optional.of(AiDiagnosticResponse.builder()
                .rootCauseCategory(category)
                .rootCauseSummary(cap(r.getRootCauseSummary().trim(), 800))
                .prerequisiteSubject(cap(prereq, 200))
                .severity(severity)
                .recommendedAction(cap(r.getRecommendedAction().trim(), 600))
                .aiModelUsed(r.getAiModelUsed())
                .build());
    }

    /**
     * Accepts a study guide only with an intuition and at least one key concept. Subject and topic
     * are always the ones that were requested, never names echoed back by the model.
     */
    public static Optional<AiStudyGuideResponse> validateStudyGuide(AiStudyGuideResponse r, String subject, String topic) {
        if (r == null || isBlank(r.getIntuition())) return Optional.empty();
        List<String> concepts = cleanList(r.getKeyConcepts(), 8, 400);
        if (concepts.isEmpty()) return Optional.empty();
        int minutes = r.getEstimatedMinutes() == null ? 5 : Math.max(1, Math.min(30, r.getEstimatedMinutes()));
        return Optional.of(AiStudyGuideResponse.builder()
                .subjectName(subject)
                .topicName(topic)
                .estimatedMinutes(minutes)
                .intuition(cap(r.getIntuition().trim(), 1200))
                .keyConcepts(concepts)
                .codeOrVisualExample(cap(r.getCodeOrVisualExample(), 3000))
                .commonPitfalls(cleanList(r.getCommonPitfalls(), 6, 400))
                .summary(cap(r.getSummary(), 600))
                .aiModelUsed(r.getAiModelUsed())
                .build());
    }

    /**
     * Accepts career guidance only with a role title and rationale. A match percentage outside
     * 0..100 is dropped (shown as "not scored") rather than trusted.
     */
    public static Optional<AiCareerRecommendationDto> validateCareer(AiCareerRecommendationDto r) {
        if (r == null || isBlank(r.getRoleTitle()) || isBlank(r.getRationale())) return Optional.empty();
        Integer match = r.getMatchPercentage();
        if (match != null && (match < 0 || match > 100)) match = null;
        return Optional.of(AiCareerRecommendationDto.builder()
                .roleTitle(cap(r.getRoleTitle().trim(), 150))
                .matchPercentage(match)
                .rationale(cap(r.getRationale().trim(), 1500))
                .verifiedStrengths(cleanList(r.getVerifiedStrengths(), 6, 300))
                .skillGaps(cleanList(r.getSkillGaps(), 6, 300))
                .recommendedElectives(cleanList(r.getRecommendedElectives(), 4, 200))
                .aiModelUsed(r.getAiModelUsed())
                .build());
    }

    // ---------------------------------------------------------------- helpers

    static List<String> cleanList(List<String> in, int maxItems, int maxLength) {
        List<String> out = new ArrayList<>();
        if (in == null) return out;
        for (String s : in) {
            if (out.size() >= maxItems) break;
            if (!isBlank(s)) out.add(cap(s.trim(), maxLength));
        }
        return out;
    }

    static String cap(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max).trim();
    }

    private static String upper(String s) {
        return s == null ? "" : s.trim().toUpperCase(Locale.ROOT);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
