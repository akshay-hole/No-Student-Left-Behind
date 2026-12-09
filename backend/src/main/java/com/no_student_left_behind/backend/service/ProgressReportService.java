package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.SemesterAcademicRecordDto;
import com.no_student_left_behind.backend.dto.StudentLongitudinalHistoryDto;
import com.no_student_left_behind.backend.entity.AdvisoryPointsLedger;
import com.no_student_left_behind.backend.entity.StudentProfile;
import com.no_student_left_behind.backend.entity.StudentWeakTopic;
import com.no_student_left_behind.backend.repository.AdvisoryPointsLedgerRepository;
import com.no_student_left_behind.backend.repository.StudentWeakTopicRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;

/**
 * Builds a consolidated progress report for one student from recorded data only
 * (academic history, weak-topic remediation, re-assessments, advisory points).
 *
 * The report carries a SHA-256 checksum over its canonical JSON body, so a copy can be
 * checked for accidental corruption or editing by recomputing the hash. It is a
 * content checksum, not a cryptographic signature.
 */
@Service
@RequiredArgsConstructor
public class ProgressReportService {

    public static final String REPORT_VERSION = "1";

    private final StudentAcademicService studentAcademicService;
    private final StudentWeakTopicRepository weakTopicRepository;
    private final AdvisoryPointsLedgerRepository pointsLedgerRepository;
    private final ReassessmentService reassessmentService;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public Map<String, Object> buildReport(StudentProfile profile) {
        String username = profile.getUser() != null ? profile.getUser().getUsername() : null;
        StudentLongitudinalHistoryDto history = studentAcademicService.getLongitudinalHistory(username, profile.getId());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("reportVersion", REPORT_VERSION);
        body.put("generatedAt", OffsetDateTime.now(ZoneOffset.UTC).withNano(0).toString());

        Map<String, Object> student = new LinkedHashMap<>();
        student.put("studentProfileId", profile.getId());
        student.put("name", history.getStudentName());
        student.put("rollNumber", history.getRollNumber());
        student.put("branch", history.getBranch());
        student.put("division", history.getDivision());
        student.put("currentYearCode", history.getCurrentYearCode());
        student.put("currentSemester", history.getCurrentSemester());
        student.put("admissionYear", history.getAdmissionYear());
        student.put("graduationYearExpected", history.getGraduationYearExpected());
        body.put("student", student);

        Map<String, Object> academics = new LinkedHashMap<>();
        academics.put("currentCgpa", history.getCurrentCgpa());
        academics.put("academicStanding", history.getAcademicStanding());
        academics.put("completedDegreeCredits", history.getCompletedDegreeCredits());
        academics.put("totalDegreeCredits", history.getTotalDegreeCredits());
        academics.put("overallAttendancePercentage", history.getOverallAttendancePercentage());
        List<Map<String, Object>> semesters = new ArrayList<>();
        for (SemesterAcademicRecordDto s : history.getSemesters()) {
            if ("UPCOMING".equalsIgnoreCase(s.getStatus())) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("semesterNumber", s.getSemesterNumber());
            m.put("yearCode", s.getYearCode());
            m.put("academicSession", s.getAcademicSession());
            m.put("status", s.getStatus());
            m.put("sgpa", s.getSgpa());
            m.put("cumulativeCgpa", s.getCumulativeCgpa());
            m.put("attendancePercentage", s.getAttendancePercentage());
            m.put("earnedCredits", s.getEarnedCredits());
            m.put("totalCredits", s.getTotalCredits());
            m.put("clearedCourses", s.getClearedCoursesCount());
            m.put("courses", s.getCoursesCount());
            semesters.add(m);
        }
        academics.put("semesters", semesters);
        body.put("academics", academics);

        List<StudentWeakTopic> weakTopics = weakTopicRepository.findByStudentProfileId(profile.getId());
        Map<String, Object> remediation = new LinkedHashMap<>();
        remediation.put("weakTopicsIdentified", weakTopics.size());
        remediation.put("weakTopicsResolved", weakTopics.stream().filter(w -> Boolean.TRUE.equals(w.getIsResolved())).count());
        remediation.put("openWeakTopics", weakTopics.stream()
                .filter(w -> !Boolean.TRUE.equals(w.getIsResolved()))
                .sorted(Comparator.comparing(w -> w.getMasteryScore() != null ? w.getMasteryScore() : 0.0))
                .map(w -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("subject", w.getSubject() != null ? w.getSubject().getCode() + " " + w.getSubject().getName() : null);
                    m.put("topic", w.getTopic() != null ? w.getTopic().getTitle() : null);
                    m.put("masteryScore", w.getMasteryScore());
                    m.put("severity", w.getSeverity());
                    return m;
                }).toList());
        remediation.put("reassessments", reassessmentService.getOverview(profile.getId()));
        body.put("remediation", remediation);

        List<AdvisoryPointsLedger> ledger = pointsLedgerRepository.findByStudentProfileIdOrderByRecordedAtDesc(profile.getId());
        Map<String, Object> points = new LinkedHashMap<>();
        points.put("currentBalance", profile.getTotalAdvisoryPoints() != null ? profile.getTotalAdvisoryPoints() : 0);
        points.put("totalCredited", ledger.stream().mapToInt(e -> e.getPointsDelta() != null && e.getPointsDelta() > 0 ? e.getPointsDelta() : 0).sum());
        points.put("totalDebited", ledger.stream().mapToInt(e -> e.getPointsDelta() != null && e.getPointsDelta() < 0 ? -e.getPointsDelta() : 0).sum());
        points.put("ledgerEntries", ledger.size());
        points.put("note", "Advisory points reward remediation effort and never affect grades.");
        body.put("advisoryPoints", points);

        Map<String, Object> report = new LinkedHashMap<>(body);
        report.put("checksumAlgorithm", "SHA-256");
        report.put("checksum", checksum(body));
        return report;
    }

    /** SHA-256 over the canonical JSON (sorted keys) of the report body, i.e. everything except the checksum fields. */
    public String checksum(Map<String, Object> body) {
        try {
            String canonical = objectMapper.copy()
                    .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true)
                    .writeValueAsString(body);
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Could not compute report checksum", e);
        }
    }
}
