package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.config.InstitutionalPolicyProperties;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ClassInsights {
    private final TeachingScopeService teaching;
    private final AssessmentSchemeRepository schemes;
    private final ExamAssessmentScoreRepository exams;
    private final ReassessmentRecordRepository retries;
    private final AttendanceRecordRepository attendance;
    private final InstitutionalPolicyProperties policy;

    public record Topic(Long id, String title, double latest, int consecutiveLows) {}
    public record Gap(Long id, String title, int assessed, int below, int repeated, double average) {}
    public record Learner(Long id, String name, String roll, List<Topic> gaps, Double forecast,
                          int examDays, Double attendance, int sessions, String risk, List<String> reasons) {}
    public record Report(String subject, double target, double pass, List<Gap> topics, List<Learner> students,
                         int predictionsChecked, Double meanAbsoluteError) {}
    private record Mark(SyllabusTopic topic, LocalDateTime at, double score) {}
    private static class Summary {
        final DoubleSummaryStatistics scores = new DoubleSummaryStatistics();
        int below, repeated;
    }

    @Transactional(readOnly = true)
    public Report report(Long subjectId, Long studentId, UserDetails caller) {
        var scope = teaching.requireAllocated(caller, subjectId);
        var roster = studentId == null ? teaching.roster(scope) : List.of(teaching.requireStudent(scope, studentId));
        var ids = roster.stream().map(StudentProfile::getId).toList();
        var published = schemes.findFirstBySubjectIdAndStatusOrderByIdDesc(subjectId, "PUBLISHED");
        double target = published.map(s -> s.getRemediationThresholdPercentage().doubleValue())
                .orElse(policy.getGapRemediationThresholdPercentage());
        double pass = published.map(s -> s.getOverallPassingPercentage().doubleValue())
                .orElse(policy.getStandardPassingPercentage());
        var codes = published.stream().flatMap(s -> s.activeComponents().stream())
                .map(AssessmentComponent::getComponentCode).collect(Collectors.toSet());
        String year = published.map(AssessmentScheme::getAcademicYear).orElse(null);
        Map<Long, List<Mark>> marks = new HashMap<>();
        Map<Long, TreeMap<LocalDate, DoubleSummaryStatistics>> days = new HashMap<>();
        Map<Long, Integer> absent = new HashMap<>();
        Map<Long, Object[]> counts = new HashMap<>();
        if (!ids.isEmpty()) {
            for (var s : exams.findBySubjectIdAndStudentProfileIdIn(subjectId, ids)) {
                if (!codes.contains(s.getExamType()) || Boolean.TRUE.equals(s.getIsExempt())
                        || (year != null && !year.isBlank() && !year.equals(s.getAcademicYear()))) continue;
                Long id = s.getStudentProfile().getId();
                if ("ABSENT".equals(s.getStatus()) || Boolean.TRUE.equals(s.getIsAbsent())) {
                    absent.merge(id, 1, Integer::sum);
                    continue;
                }
                if (!"SUBMITTED".equals(s.getStatus()) || !valid(s.getPercentage())) continue;
                LocalDate date = s.getExamDate();
                if (date == null && s.getCreatedAt() != null) date = s.getCreatedAt().toLocalDate();
                if (date == null) continue;
                days.computeIfAbsent(id, k -> new TreeMap<>()).computeIfAbsent(date, k -> new DoubleSummaryStatistics())
                        .accept(s.getPercentage());
                if (s.getTopic() != null && subjectId.equals(s.getTopic().getSubject().getId())) {
                    var at = s.getCreatedAt() != null && date.equals(s.getCreatedAt().toLocalDate())
                            ? s.getCreatedAt() : date.atStartOfDay();
                    marks.computeIfAbsent(id, k -> new ArrayList<>()).add(new Mark(s.getTopic(), at, s.getPercentage()));
                }
            }
            for (var r : retries.findBySubjectIdAndStudentProfileIdIn(subjectId, ids)) {
                if (r.getTopic() != null && subjectId.equals(r.getTopic().getSubject().getId())
                        && valid(r.getPostScore()) && r.getAssessedAt() != null)
                    marks.computeIfAbsent(r.getStudentProfile().getId(), k -> new ArrayList<>())
                            .add(new Mark(r.getTopic(), r.getAssessedAt(), r.getPostScore()));
            }
            for (var row : attendance.countBySubjectForStudents(subjectId, ids)) counts.put((Long) row[0], row);
        }

        Map<Long, Summary> summaries = new HashMap<>();
        Map<Long, String> titles = new HashMap<>();
        var students = new ArrayList<Learner>();
        var errors = new DoubleSummaryStatistics();
        for (var student : roster) {
            Long id = student.getId();
            var groups = marks.getOrDefault(id, List.of()).stream()
                    .collect(Collectors.groupingBy(m -> m.topic().getId()));
            var gaps = new ArrayList<Topic>();
            groups.forEach((key, history) -> {
                history.sort(Comparator.comparing(Mark::at).reversed());
                var latest = history.get(0);
                var title = latest.topic().getTitle();
                titles.put(key, title);
                var summary = summaries.computeIfAbsent(key, k -> new Summary());
                summary.scores.accept(latest.score());
                int lows = (int) history.stream().takeWhile(m -> m.score() < target).count();
                if (lows > 0) {
                    gaps.add(new Topic(key, title, latest.score(), lows));
                    summary.below++;
                    if (lows > 1) summary.repeated++;
                }
            });
            gaps.sort(Comparator.comparingInt(Topic::consecutiveLows).reversed().thenComparingDouble(Topic::latest));
            var history = days.getOrDefault(id, new TreeMap<>()).values().stream()
                    .map(DoubleSummaryStatistics::getAverage).toList();
            for (int i = 2; i < history.size(); i++)
                errors.accept(Math.abs(predict(history, i) - history.get(i)));
            Double forecast = history.size() < 2 ? null : predict(history, history.size());
            var row = counts.get(id);
            int sessions = row == null ? 0 : ((Number) row[1]).intValue();
            Double rate = sessions == 0 ? null : 100.0 * ((Number) row[2]).intValue() / sessions;
            var reasons = new ArrayList<String>();
            boolean critical = false;
            if (forecast != null && forecast < target) {
                critical = forecast < pass;
                reasons.add(critical ? "Forecast below pass threshold" : "Forecast below remediation target");
            }
            if (rate != null && sessions >= policy.getAttendanceAlertMinSessions()
                    && rate < policy.getAttendanceDeficitThresholdPercentage()) {
                critical |= rate < policy.getRiskCriticalAttendancePercentage();
                reasons.add("Low attendance");
            }
            if (absent.containsKey(id)) reasons.add("Missed assessments (" + absent.get(id) + ")");
            if (!gaps.isEmpty()) {
                critical |= gaps.size() >= policy.getRiskCriticalOpenWeakTopics();
                reasons.add(gaps.get(0).consecutiveLows() > 1 ? "Repeated difficulty" : "Topic below target");
            }
            String risk = critical ? "High" : !reasons.isEmpty() ? "Review" : forecast == null ? "Insufficient data" : "On track";
            var user = student.getUser();
            students.add(new Learner(id, user.getFirstName() + " " + user.getLastName(), student.getRollNumber(),
                    gaps, forecast, history.size(), rate, sessions, risk, reasons));
        }
        students.sort(Comparator.comparingInt((Learner s) -> List.of("High", "Review", "Insufficient data", "On track")
                .indexOf(s.risk())).thenComparing(Learner::roll));
        var topics = summaries.entrySet().stream().map(e -> {
            var s = e.getValue();
            return new Gap(e.getKey(), titles.get(e.getKey()), (int) s.scores.getCount(), s.below, s.repeated, s.scores.getAverage());
        }).sorted(Comparator.comparingInt(Gap::below).reversed().thenComparingDouble(Gap::average)).toList();
        return new Report(scope.subject().getName(), target, pass, topics, students,
                (int) errors.getCount(), errors.getCount() == 0 ? null : errors.getAverage());
    }

    private static boolean valid(Double score) {
        return score != null && score >= 0 && score <= 100;
    }

    // Rolling one-step forecast. Never include the predicted day in its own estimate.
    private static double predict(List<Double> days, int end) {
        double total = 0;
        int weights = 0, weight = 1;
        for (int i = Math.max(0, end - 3); i < end; i++, weight++) {
            total += days.get(i) * weight;
            weights += weight;
        }
        return total / weights;
    }
}
