package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.config.InstitutionalPolicyProperties;
import com.no_student_left_behind.backend.dto.FacultyCohortStudentDto;
import com.no_student_left_behind.backend.entity.StudentWeakTopic;
import com.no_student_left_behind.backend.repository.AssignedMicroTaskRepository;
import com.no_student_left_behind.backend.repository.DiagnosticAttemptRepository;
import com.no_student_left_behind.backend.repository.StudentWeakTopicRepository;
import com.no_student_left_behind.backend.repository.SubjectEnrollmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Early-warning insights for a faculty member's cohort, computed only from recorded data:
 * current-semester attendance, unresolved weak topics (< remediation threshold), CGPA,
 * diagnostic attempts and remedial tasks. Nothing is estimated or invented: a signal with
 * no data behind it is reported as null and never triggers a flag.
 */
@Service
@RequiredArgsConstructor
public class FacultyInsightsService {

    public enum RiskLevel { CRITICAL, WARNING, OK }

    public record RiskInput(Double attendance, int openWeakTopics, Double cgpa, int overdueTasks) {}

    public record RiskReason(RiskLevel level, String category, String text) {}

    public record RiskResult(RiskLevel level, List<RiskReason> reasons) {
        public String primaryCategory() { return reasons.isEmpty() ? "NONE" : reasons.get(0).category(); }
    }

    private final FacultyService facultyService;
    private final DepartmentScopeService departmentScopeService;
    private final StudentWeakTopicRepository weakTopicRepository;
    private final SubjectEnrollmentRepository enrollmentRepository;
    private final DiagnosticAttemptRepository diagnosticAttemptRepository;
    private final AssignedMicroTaskRepository taskRepository;
    private final InstitutionalPolicyProperties policy;

    /** Deterministic, documented early-warning rules. Reasons are ordered most severe first. */
    public static RiskResult evaluateRisk(RiskInput in, InstitutionalPolicyProperties p) {
        List<RiskReason> reasons = new ArrayList<>();
        double attThreshold = p.getAttendanceDeficitThresholdPercentage();
        if (in.attendance() != null) {
            if (in.attendance() < p.getRiskCriticalAttendancePercentage()) {
                reasons.add(new RiskReason(RiskLevel.CRITICAL, "ATTENDANCE",
                        String.format("Attendance %.1f%% (critical, below %.0f%%)", in.attendance(), p.getRiskCriticalAttendancePercentage())));
            } else if (in.attendance() < attThreshold) {
                reasons.add(new RiskReason(RiskLevel.WARNING, "ATTENDANCE",
                        String.format("Attendance %.1f%% (below %.0f%%)", in.attendance(), attThreshold)));
            }
        }
        if (in.openWeakTopics() > 0) {
            boolean critical = in.openWeakTopics() >= p.getRiskCriticalOpenWeakTopics();
            reasons.add(new RiskReason(critical ? RiskLevel.CRITICAL : RiskLevel.WARNING, "WEAK_TOPICS",
                    String.format("%d unresolved weak topic%s below %.0f%%", in.openWeakTopics(),
                            in.openWeakTopics() == 1 ? "" : "s", p.getGapRemediationThresholdPercentage())));
        }
        if (in.cgpa() != null && in.cgpa() > 0) {
            if (in.cgpa() < p.getRiskCriticalCgpa()) {
                reasons.add(new RiskReason(RiskLevel.CRITICAL, "CGPA",
                        String.format("CGPA %.2f (below %.1f)", in.cgpa(), p.getRiskCriticalCgpa())));
            } else if (in.cgpa() < p.getRiskWarningCgpa()) {
                reasons.add(new RiskReason(RiskLevel.WARNING, "CGPA",
                        String.format("CGPA %.2f (below %.1f)", in.cgpa(), p.getRiskWarningCgpa())));
            }
        }
        if (in.overdueTasks() > 0) {
            reasons.add(new RiskReason(RiskLevel.WARNING, "TASKS",
                    String.format("%d overdue remedial task%s", in.overdueTasks(), in.overdueTasks() == 1 ? "" : "s")));
        }
        reasons.sort(Comparator.comparing(RiskReason::level)); // CRITICAL < WARNING by enum order
        RiskLevel level = reasons.isEmpty() ? RiskLevel.OK : reasons.get(0).level();
        return new RiskResult(level, reasons);
    }

    static String recommendedIntervention(String category, String weakestTopic) {
        return switch (category) {
            case "ATTENDANCE" -> "Attendance counselling: review the absences and agree a recovery plan";
            case "WEAK_TOPICS" -> weakestTopic != null
                    ? "Assign remedial work on " + weakestTopic + " and schedule a re-assessment"
                    : "Assign remedial work on the weak topics and schedule a re-assessment";
            case "CGPA" -> "Schedule a 1-on-1 academic review";
            case "TASKS" -> "Follow up on the overdue remedial tasks";
            default -> "No action needed";
        };
    }

    /** The cohort the caller may see: faculty = their department, dept admin = authorised departments, admin = all. */
    private List<FacultyCohortStudentDto> scopedCohort(UserDetails userDetails) {
        return scopeForCaller(userDetails).stream().filter(s -> "Active".equalsIgnoreCase(s.getStatus())).toList();
    }

    /**
     * Cohort visible to the caller, including inactive accounts. Department admins are always
     * restricted to their authorised departments (previously a dept admin without a faculty
     * profile received every student in the institution).
     */
    public List<FacultyCohortStudentDto> scopeForCaller(UserDetails userDetails) {
        Set<String> roles = userDetails.getAuthorities().stream().map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
        if (roles.contains("ROLE_ADMIN")) {
            return facultyService.getAllCohortStudents();
        }
        if (roles.contains("ROLE_DEPT_ADMIN")) {
            Set<String> depts = departmentScopeService.getUserAuthorizedDepartmentNames(userDetails.getUsername()).stream()
                    .filter(Objects::nonNull)
                    .map(d -> d.trim().toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
            return facultyService.getAllCohortStudents().stream()
                    .filter(s -> s.getDepartment() != null && depts.contains(s.getDepartment().trim().toLowerCase(Locale.ROOT)))
                    .toList();
        }
        // Faculty: own department (exact name) plus students they teach; nothing without a faculty profile.
        return facultyService.getCohortStudents(userDetails.getUsername());
    }

    private static Map<Long, long[]> rows(List<Object[]> rows) {
        Map<Long, long[]> out = new HashMap<>();
        for (Object[] r : rows) {
            long[] v = new long[r.length - 1];
            for (int i = 1; i < r.length; i++) v[i - 1] = r[i] == null ? 0 : ((Number) r[i]).longValue();
            out.put((Long) r[0], v);
        }
        return out;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getInsights(UserDetails userDetails) {
        List<FacultyCohortStudentDto> cohort = scopedCohort(userDetails);
        List<Long> ids = cohort.stream().map(FacultyCohortStudentDto::getId).toList();
        LocalDate today = LocalDate.now(ZoneId.of(policy.getInstitutionTimezone()));

        Map<Long, Double> attendance = new HashMap<>();
        Map<Long, long[]> diagnostics = Map.of();
        Map<Long, long[]> tasks = Map.of();
        List<StudentWeakTopic> weakTopics = List.of();
        if (!ids.isEmpty()) {
            for (Object[] r : enrollmentRepository.averageCurrentSemesterAttendance(ids)) {
                if (r[1] != null) attendance.put((Long) r[0], Math.round(((Number) r[1]).doubleValue() * 10.0) / 10.0);
            }
            diagnostics = rows(diagnosticAttemptRepository.countSubmittedByStudents(ids));
            tasks = rows(taskRepository.countOpenTasksByStudents(ids, today));
            weakTopics = weakTopicRepository.findByStudentIdsWithDetails(ids);
        }
        Map<Long, List<StudentWeakTopic>> openByStudent = weakTopics.stream()
                .filter(w -> !Boolean.TRUE.equals(w.getIsResolved()))
                .collect(Collectors.groupingBy(w -> w.getStudentProfile().getId()));
        Map<Long, Long> resolvedByStudent = weakTopics.stream()
                .filter(w -> Boolean.TRUE.equals(w.getIsResolved()))
                .collect(Collectors.groupingBy(w -> w.getStudentProfile().getId(), Collectors.counting()));

        List<Map<String, Object>> students = new ArrayList<>();
        List<Map<String, Object>> alerts = new ArrayList<>();
        int critical = 0, warning = 0, diagnosticTaken = 0;
        long awaitingVerification = 0;
        for (FacultyCohortStudentDto s : cohort) {
            List<StudentWeakTopic> open = openByStudent.getOrDefault(s.getId(), List.of());
            long[] task = tasks.getOrDefault(s.getId(), new long[]{0, 0, 0});
            long diag = diagnostics.getOrDefault(s.getId(), new long[]{0})[0];
            Double att = attendance.get(s.getId());
            RiskResult risk = evaluateRisk(new RiskInput(att, open.size(), s.getCurrentCgpa(), (int) task[1]), policy);
            Optional<StudentWeakTopic> weakest = open.stream()
                    .min(Comparator.comparing(w -> w.getMasteryScore() != null ? w.getMasteryScore() : 0.0));
            String weakestLabel = weakest.map(FacultyInsightsService::topicLabel).orElse(null);

            if (risk.level() == RiskLevel.CRITICAL) critical++;
            else if (risk.level() == RiskLevel.WARNING) warning++;
            if (diag > 0) diagnosticTaken++;
            awaitingVerification += task[2];

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("name", s.getName());
            m.put("rollNumber", s.getRollNumber());
            m.put("email", s.getEmail());
            m.put("department", s.getDepartment());
            m.put("currentYearCode", s.getCurrentYearCode());
            m.put("currentSemester", s.getCurrentSemester());
            m.put("division", s.getDivision());
            m.put("cgpa", s.getCurrentCgpa());
            m.put("advisoryPoints", s.getAdvisoryPoints());
            m.put("attendance", att);
            m.put("openWeakTopics", open.size());
            m.put("resolvedWeakTopics", resolvedByStudent.getOrDefault(s.getId(), 0L));
            m.put("weakestTopic", weakestLabel);
            m.put("diagnosticAttempts", diag);
            m.put("pendingTasks", task[0]);
            m.put("overdueTasks", task[1]);
            m.put("awaitingVerification", task[2]);
            m.put("riskLevel", risk.level().name());
            m.put("riskReasons", risk.reasons().stream().map(RiskReason::text).toList());
            students.add(m);

            if (risk.level() != RiskLevel.OK) {
                Map<String, Object> a = new LinkedHashMap<>();
                a.put("studentId", s.getId());
                a.put("name", s.getName());
                a.put("rollNumber", s.getRollNumber());
                a.put("attendance", att);
                a.put("weakTopicsCount", open.size());
                a.put("severity", risk.level() == RiskLevel.CRITICAL ? "Critical" : "Warning");
                a.put("reasons", risk.reasons().stream().map(RiskReason::text).toList());
                a.put("primaryRisk", risk.reasons().get(0).text());
                a.put("persistentGap", weakestLabel);
                a.put("recommendedIntervention", recommendedIntervention(risk.primaryCategory(), weakestLabel));
                alerts.add(a);
            }
        }
        alerts.sort(Comparator.comparing((Map<String, Object> a) -> "Critical".equals(a.get("severity")) ? 0 : 1)
                .thenComparing(a -> -((Number) a.get("weakTopicsCount")).intValue()));

        List<Double> attValues = students.stream().map(m -> (Double) m.get("attendance")).filter(Objects::nonNull).toList();
        List<Double> cgpaValues = cohort.stream().map(FacultyCohortStudentDto::getCurrentCgpa).filter(c -> c != null && c > 0).toList();

        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("totalStudents", cohort.size());
        metrics.put("criticalCount", critical);
        metrics.put("warningCount", warning);
        metrics.put("atRiskCount", critical + warning);
        metrics.put("goodStandingCount", cohort.size() - critical - warning);
        metrics.put("averageAttendance", attValues.isEmpty() ? null
                : Math.round(attValues.stream().mapToDouble(Double::doubleValue).average().orElse(0) * 10.0) / 10.0);
        metrics.put("studentsWithAttendanceData", attValues.size());
        metrics.put("averageCgpa", cgpaValues.isEmpty() ? null
                : Math.round(cgpaValues.stream().mapToDouble(Double::doubleValue).average().orElse(0) * 100.0) / 100.0);
        metrics.put("diagnosticTakenCount", diagnosticTaken);
        metrics.put("awaitingVerificationCount", awaitingVerification);

        Map<String, Object> thresholds = new LinkedHashMap<>();
        thresholds.put("attendance", policy.getAttendanceDeficitThresholdPercentage());
        thresholds.put("criticalAttendance", policy.getRiskCriticalAttendancePercentage());
        thresholds.put("remediation", policy.getGapRemediationThresholdPercentage());
        thresholds.put("warningCgpa", policy.getRiskWarningCgpa());
        thresholds.put("criticalCgpa", policy.getRiskCriticalCgpa());
        thresholds.put("criticalOpenWeakTopics", policy.getRiskCriticalOpenWeakTopics());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("generatedAt", Instant.now());
        res.put("thresholds", thresholds);
        res.put("metrics", metrics);
        res.put("students", students);
        res.put("alerts", alerts);
        res.put("topicClusters", topicClusters(openByStudent.values().stream().flatMap(List::stream).toList(), ids));
        return res;
    }

    private static String topicLabel(StudentWeakTopic w) {
        String subject = w.getSubject() != null ? w.getSubject().getCode() : null;
        String topic = w.getTopic() != null ? w.getTopic().getTitle() : (w.getSubject() != null ? w.getSubject().getName() : "Unknown topic");
        return subject != null ? subject + " · " + topic : topic;
    }

    /** Unresolved weak topics shared by several students, with the share of enrolled students affected. */
    private List<Map<String, Object>> topicClusters(List<StudentWeakTopic> open, List<Long> cohortIds) {
        Map<String, List<StudentWeakTopic>> groups = open.stream().filter(w -> w.getSubject() != null)
                .collect(Collectors.groupingBy(w -> w.getSubject().getId() + "|" + (w.getTopic() != null ? w.getTopic().getId() : "S")));
        Set<Long> subjectIds = open.stream().filter(w -> w.getSubject() != null).map(w -> w.getSubject().getId()).collect(Collectors.toSet());
        Map<Long, Long> enrolled = new HashMap<>();
        if (!subjectIds.isEmpty() && !cohortIds.isEmpty()) {
            for (Object[] r : enrollmentRepository.countEnrolledBySubject(cohortIds, subjectIds)) {
                enrolled.put((Long) r[0], ((Number) r[1]).longValue());
            }
        }
        List<Map<String, Object>> out = new ArrayList<>();
        int idx = 1;
        for (List<StudentWeakTopic> g : groups.values()) {
            StudentWeakTopic first = g.get(0);
            long struggling = g.stream().map(w -> w.getStudentProfile().getId()).distinct().count();
            Long total = enrolled.get(first.getSubject().getId());
            if (total != null && total < struggling) total = struggling;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", idx++);
            m.put("subjectId", first.getSubject().getId());
            m.put("subject", first.getSubject().getCode() + " · " + first.getSubject().getName());
            m.put("topicId", first.getTopic() != null ? first.getTopic().getId() : null);
            m.put("topic", first.getTopic() != null ? first.getTopic().getTitle() : "Subject-level gap");
            m.put("unit", first.getTopic() != null && first.getTopic().getUnitNumber() != null ? "Unit " + first.getTopic().getUnitNumber() : null);
            m.put("strugglingStudentsCount", struggling);
            m.put("totalStudentsCount", total);
            m.put("failingPercentage", total != null && total > 0 ? Math.round(100.0 * struggling / total) : null);
            m.put("averageMastery", Math.round(g.stream().mapToDouble(w -> w.getMasteryScore() != null ? w.getMasteryScore() : 0.0)
                    .average().orElse(0) * 10.0) / 10.0);
            out.add(m);
        }
        out.sort(Comparator.comparing((Map<String, Object> m) -> -((Number) m.get("strugglingStudentsCount")).longValue())
                .thenComparing(m -> ((Number) m.get("averageMastery")).doubleValue()));
        return out.size() > 12 ? out.subList(0, 12) : out;
    }
}
