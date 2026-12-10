package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.OpportunityRequest;
import com.no_student_left_behind.backend.entity.StudentOpportunityProgress;

import java.net.URI;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Pure rules for learning opportunities (no Spring, no database): catalogue validation,
 * visibility, transparent matching to a student's recorded gaps, and the progress state machine.
 */
public final class OpportunityRules {

    private OpportunityRules() {}

    public static final Set<String> CATEGORIES = Set.of(
            "COURSE", "CERTIFICATION", "WEBINAR", "WORKSHOP", "BOOTCAMP", "INTERNSHIP", "HACKATHON", "RESEARCH");
    public static final int DEFAULT_POINTS = 100;
    public static final int MAX_POINTS = 500;

    // Student actions
    public static final String SAVE = "SAVE";
    public static final String ENROLL = "ENROLL";
    public static final String SUBMIT_COMPLETION = "SUBMIT_COMPLETION";
    public static final String WITHDRAW_SUBMISSION = "WITHDRAW_SUBMISSION";
    public static final String REMOVE = "REMOVE";
    public static final Set<String> STUDENT_ACTIONS = Set.of(SAVE, ENROLL, SUBMIT_COMPLETION, WITHDRAW_SUBMISSION, REMOVE);

    /** Ordered from most to least relevant. */
    public enum Relevance { WEAK_TOPIC, SUBJECT_GAP, CURRENT_SUBJECT, GENERAL, OTHER }

    /** What an opportunity targets. */
    public record Target(Long subjectId, String subjectName, Map<Long, String> topics, String department,
                         LocalDate deadline, boolean active) {}

    /** A student's recorded situation (all from real data). */
    public record StudentContext(String branch,
                                 Map<Long, String> openWeakTopics,
                                 Map<Long, Integer> openWeakTopicsBySubject,
                                 Map<Long, Double> subjectPercentages,
                                 Set<Long> currentSubjectIds,
                                 double gapThreshold) {}

    public record Match(Relevance relevance, List<String> reasons) {}

    // ---------------------------------------------------------------- catalogue

    public static OpportunityRequest normalize(OpportunityRequest r) {
        String category = trim(r.getCategory());
        return OpportunityRequest.builder()
                .title(trim(r.getTitle()))
                .provider(trim(r.getProvider()))
                .category(category == null || category.isEmpty() ? "COURSE" : category.toUpperCase(Locale.ROOT))
                .domain(blankToNull(r.getDomain()))
                .description(blankToNull(r.getDescription()))
                .badgeText(blankToNull(r.getBadgeText()))
                .externalUrl(blankToNull(r.getExternalUrl()))
                .deadlineDate(r.getDeadlineDate())
                .advisoryPointsReward(r.getAdvisoryPointsReward() == null ? DEFAULT_POINTS : r.getAdvisoryPointsReward())
                .estimatedHours(r.getEstimatedHours())
                .subjectId(r.getSubjectId())
                .topicIds(r.getTopicIds() == null ? List.of() : r.getTopicIds().stream().filter(Objects::nonNull).distinct().toList())
                .department(blankToNull(r.getDepartment()))
                .build();
    }

    /**
     * Problems with a normalized request; empty when it can be saved. A past deadline is only
     * rejected when the deadline is being set or changed ({@code previousDeadline} differs).
     */
    public static List<String> validate(OpportunityRequest r, LocalDate today, LocalDate previousDeadline) {
        List<String> errors = new ArrayList<>();
        if (isBlank(r.getTitle())) errors.add("Title is required.");
        else if (r.getTitle().length() > 200) errors.add("Title must be at most 200 characters.");
        if (isBlank(r.getProvider())) errors.add("Provider is required (e.g. NPTEL, Coursera, college club).");
        else if (r.getProvider().length() > 100) errors.add("Provider must be at most 100 characters.");
        if (!CATEGORIES.contains(r.getCategory())) errors.add("Category must be one of " + new TreeSet<>(CATEGORIES) + ".");
        if (r.getDomain() != null && r.getDomain().length() > 100) errors.add("Domain must be at most 100 characters.");
        if (r.getDescription() != null && r.getDescription().length() > 4000) errors.add("Description must be at most 4000 characters.");
        if (r.getBadgeText() != null && r.getBadgeText().length() > 50) errors.add("Badge must be at most 50 characters.");
        if (r.getExternalUrl() != null && !isHttpUrl(r.getExternalUrl())) errors.add("Link must be a full http(s) URL.");
        if (r.getDeadlineDate() != null && r.getDeadlineDate().isBefore(today)
                && !r.getDeadlineDate().equals(previousDeadline)) {
            errors.add("Deadline cannot be in the past.");
        }
        Integer points = r.getAdvisoryPointsReward();
        if (points == null || points < 0 || points > MAX_POINTS) errors.add("Advisory points must be between 0 and " + MAX_POINTS + ".");
        Integer hours = r.getEstimatedHours();
        if (hours != null && (hours < 1 || hours > 1000)) errors.add("Estimated hours must be between 1 and 1000.");
        if (r.getSubjectId() == null && r.getTopicIds() != null && !r.getTopicIds().isEmpty()) {
            errors.add("Choose the subject before choosing topics.");
        }
        return errors;
    }

    public static boolean isHttpUrl(String s) {
        if (s == null || s.length() > 500) return false;
        try {
            URI u = new URI(s.trim());
            String scheme = u.getScheme();
            return ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)) && u.getHost() != null;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean isExpired(LocalDate deadline, LocalDate today) {
        return deadline != null && deadline.isBefore(today);
    }

    /** Active, not past its deadline, and meant for the student's department. */
    public static boolean isVisible(Target t, String branch, LocalDate today) {
        if (!t.active() || isExpired(t.deadline(), today)) return false;
        return t.department() == null || t.department().isBlank() || departmentMatches(t.department(), branch);
    }

    /**
     * Same lenient rule used for faculty cohorts: "Computer Engineering" matches
     * "Department of Computer Engineering".
     */
    public static boolean departmentMatches(String department, String branch) {
        if (department == null || branch == null || branch.isBlank()) return false;
        String d = department.trim().toLowerCase(Locale.ROOT);
        String b = branch.trim().toLowerCase(Locale.ROOT);
        return d.equals(b) || d.contains(b) || b.contains(d);
    }

    public static String deadlineLabel(LocalDate deadline, LocalDate today) {
        if (deadline == null) return null;
        if (deadline.isBefore(today)) return "Closed " + deadline.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH));
        if (deadline.equals(today)) return "Closes today";
        return "Closes " + deadline.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH));
    }

    // ---------------------------------------------------------------- matching

    /** Explains, from recorded data only, why an opportunity is relevant to a student. */
    public static Match match(Target t, StudentContext c) {
        List<String> reasons = new ArrayList<>();
        Map<Long, String> topics = t.topics() == null ? Map.of() : t.topics();

        for (Map.Entry<Long, String> e : topics.entrySet()) {
            if (c.openWeakTopics().containsKey(e.getKey())) {
                reasons.add("Targets your open weak topic: " + e.getValue());
            }
        }
        if (!reasons.isEmpty()) return new Match(Relevance.WEAK_TOPIC, reasons);

        Long subjectId = t.subjectId();
        if (subjectId != null) {
            String name = t.subjectName() != null ? t.subjectName() : "this subject";
            int weak = c.openWeakTopicsBySubject().getOrDefault(subjectId, 0);
            Double pct = c.subjectPercentages().get(subjectId);
            if (weak > 0) {
                reasons.add(name + ": " + weak + " open weak topic" + (weak == 1 ? "" : "s"));
            }
            if (pct != null && pct < c.gapThreshold()) {
                reasons.add(String.format(Locale.ENGLISH, "%s: %.0f%% recorded, below the %.0f%% benchmark", name, pct, c.gapThreshold()));
            }
            if (!reasons.isEmpty()) return new Match(Relevance.SUBJECT_GAP, reasons);
            if (c.currentSubjectIds().contains(subjectId)) {
                return new Match(Relevance.CURRENT_SUBJECT, List.of("Related to your current subject " + name));
            }
            return new Match(Relevance.OTHER, List.of("Related to " + name));
        }
        return new Match(Relevance.GENERAL, List.of("Open to all students"));
    }

    // ---------------------------------------------------------------- progress

    /**
     * Next status for a student action, or {@code null} when the action removes the record.
     * Throws IllegalStateException (HTTP 409) for transitions that are not allowed.
     */
    public static String nextStatus(String current, String action) {
        if (StudentOpportunityProgress.VERIFIED.equals(current)) {
            throw new IllegalStateException("This completion is already verified and can no longer be changed.");
        }
        switch (action) {
            case SAVE -> {
                if (current == null) return StudentOpportunityProgress.SAVED;
                throw new IllegalStateException("You are already tracking this opportunity.");
            }
            case ENROLL -> {
                if (current == null || StudentOpportunityProgress.SAVED.equals(current)
                        || StudentOpportunityProgress.REJECTED.equals(current)) {
                    return StudentOpportunityProgress.ENROLLED;
                }
                throw new IllegalStateException("You cannot mark this as enrolled from its current state.");
            }
            case SUBMIT_COMPLETION -> {
                if (StudentOpportunityProgress.COMPLETION_SUBMITTED.equals(current)) {
                    throw new IllegalStateException("Your completion is already waiting for review.");
                }
                return StudentOpportunityProgress.COMPLETION_SUBMITTED;
            }
            case WITHDRAW_SUBMISSION -> {
                if (StudentOpportunityProgress.COMPLETION_SUBMITTED.equals(current)) return StudentOpportunityProgress.ENROLLED;
                throw new IllegalStateException("There is no pending completion to withdraw.");
            }
            case REMOVE -> {
                if (current == null) throw new IllegalStateException("You are not tracking this opportunity.");
                if (StudentOpportunityProgress.COMPLETION_SUBMITTED.equals(current)) {
                    throw new IllegalStateException("Withdraw your pending completion before removing this opportunity.");
                }
                return null;
            }
            default -> throw new IllegalArgumentException("Unknown action: " + action);
        }
    }

    // ---------------------------------------------------------------- helpers

    private static String trim(String s) {
        return s == null ? null : s.trim();
    }

    private static String blankToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
