package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.dto.*;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.*;
import com.no_student_left_behind.backend.service.DashboardService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.no_student_left_behind.backend.config.AcademicCalendar;
import com.no_student_left_behind.backend.config.InstitutionalPolicyProperties;
import com.no_student_left_behind.backend.service.StudentAcademicService;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DashboardServiceImpl implements DashboardService {

    private final StudentProfileRepository studentProfileRepository;
    private final AssignedMicroTaskRepository microTaskRepository;
    private final StudentWeakTopicRepository weakTopicRepository;
    private final LearningOpportunityRepository opportunityRepository;
    private final StudentOpportunityRecommendationRepository recommendationRepository;
    private final AdvisoryPointsLedgerRepository pointsLedgerRepository;
    private final SubjectRepository subjectRepository;
    private final SyllabusTopicRepository topicRepository;
    private final SubjectEnrollmentRepository enrollmentRepository;
    private final StudentAcademicService studentAcademicService;
    private final InstitutionalPolicyProperties policy;

    @Override
    @Transactional(readOnly = true)
    public DashboardSummaryDto getStudentDashboard(Long studentProfileId) {
        if (studentProfileId == null) {
            throw new IllegalArgumentException("Student profile ID cannot be null.");
        }
        StudentProfile profile = studentProfileRepository.findById(studentProfileId)
                .orElseThrow(() -> new IllegalArgumentException("Student profile not found with ID: " + studentProfileId));

        return buildDashboardForProfile(profile);
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardSummaryDto getDashboardByUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username cannot be null or blank.");
        }
        StudentProfile profile = studentProfileRepository.findByUserUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Student profile not found for username: " + username));
        return buildDashboardForProfile(profile);
    }

    private DashboardSummaryDto buildDashboardForProfile(StudentProfile profile) {
        User user = profile.getUser();
        String studentName = user != null ? (user.getFirstName() + " " + (user.getLastName() != null ? user.getLastName() : "")).trim()
                : ("Student " + profile.getRollNumber());
        LocalDate today = LocalDate.now(ZoneId.of(policy.getInstitutionTimezone()));
        String academicYear = AcademicCalendar.academicYearLabel(today);

        // Tasks: only real assigned tasks.
        List<AssignedMicroTask> tasks = microTaskRepository.findByStudentProfileIdOrderByDueDateAsc(profile.getId());
        int pendingTasksCount = (int) tasks.stream()
                .filter(t -> "PENDING".equalsIgnoreCase(t.getStatus()) || "SUBMITTED_FOR_REVIEW".equalsIgnoreCase(t.getStatus()))
                .count();
        List<TaskDto> taskDtos = tasks.stream()
                .filter(t -> !"COMPLETED".equalsIgnoreCase(t.getStatus()) && !"COMPLETED_VERIFIED".equalsIgnoreCase(t.getStatus()))
                .map(t -> TaskDto.builder()
                        .id(t.getId())
                        .title(t.getTitle())
                        .subject(t.getSubject() != null ? t.getSubject().getSubjectName() : null)
                        .dueTime(formatDue(t, today))
                        .priority(t.getPriority())
                        .status(t.getStatus())
                        .points(t.getPointsReward())
                        .build())
                .collect(Collectors.toList());

        // Weak topics: only persisted diagnoses.
        List<StudentWeakTopic> weakTopics = weakTopicRepository.findByStudentProfileId(profile.getId());
        List<ImprovementAreaDto> improvementDtos = weakTopics.stream()
                .filter(w -> !Boolean.TRUE.equals(w.getIsResolved()))
                .map(w -> ImprovementAreaDto.builder()
                        .id(w.getId())
                        .title(w.getTopic() != null ? w.getTopic().getTopicName()
                                : (w.getSubject() != null ? w.getSubject().getSubjectName() + " (subject-level gap)" : "Subject-level gap"))
                        .subject(w.getSubject() != null ? w.getSubject().getSubjectName() : null)
                        .score(w.getMasteryScore())
                        .severity(w.getSeverity())
                        .rootCause(w.getRootCauseSummary())
                        .prerequisiteTopic(w.getTopic() != null && w.getTopic().getPrerequisiteTopic() != null
                                ? w.getTopic().getPrerequisiteTopic().getTopicName() : null)
                        .isResolved(w.getIsResolved())
                        .build())
                .collect(Collectors.toList());
        int resolvedTopics = (int) weakTopics.stream().filter(w -> Boolean.TRUE.equals(w.getIsResolved())).count();

        // Opportunities: personalised recommendations carry a real match score; the general
        // catalogue is shown without one rather than with an invented percentage.
        List<StudentOpportunityRecommendation> recs = recommendationRepository.findByStudentProfileIdOrderByMatchScoreDesc(profile.getId());
        List<OpportunityDto> oppDtos;
        if (!recs.isEmpty()) {
            oppDtos = recs.stream().map(r -> toOpportunity(r.getOpportunity(), r.getMatchScore())).collect(Collectors.toList());
        } else {
            oppDtos = opportunityRepository.findByIsActiveTrue().stream()
                    .map(op -> toOpportunity(op, null)).collect(Collectors.toList());
        }

        // Recent activity: the real points ledger.
        List<AdvisoryPointsLedger> ledger = pointsLedgerRepository.findByStudentProfileIdOrderByRecordedAtDesc(profile.getId());
        List<ActivityDto> activityDtos = ledger.stream().limit(5).map(l -> ActivityDto.builder()
                .id(l.getId())
                .title(l.getActivityType() != null ? l.getActivityType().replace("_", " ") : "Points update")
                .description(l.getDescription())
                .timeAgo(timeAgo(l.getRecordedAt()))
                .points(l.getPointsDelta())
                .type(l.getActivityType())
                .build()).collect(Collectors.toList());

        // Skill radar: current-semester subject percentages from the official marks ledger.
        List<SubjectSkillDto> radarSkills = radarSkillsFor(profile);
        int subjectsCount = profile.getCurrentSemester() != null
                ? enrollmentRepository.findByStudentProfileIdAndSemesterNumberWithSubject(profile.getId(), profile.getCurrentSemester()).size()
                : 0;

        int points = profile.getTotalAdvisoryPoints() != null ? Math.max(0, profile.getTotalAdvisoryPoints()) : 0;
        int pointsTarget = policy.getAdvisoryPointsTarget();
        double progressPct = pointsTarget > 0 ? Math.min(100.0, (double) points / pointsTarget * 100.0) : 0.0;

        return DashboardSummaryDto.builder()
                .studentName(studentName)
                .rollNumber(profile.getRollNumber())
                .department(profile.getBranch())
                .yearCode(profile.getCurrentYearCode())
                .academicYearLabel(profile.getCurrentYearCode() != null ? profile.getCurrentYearCode() + " " + academicYear : academicYear)
                .currentDateBadge(today.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)).toUpperCase(Locale.ENGLISH))
                .currentSemester(profile.getCurrentSemester())
                .division(profile.getDivision())
                .admissionYear(profile.getAdmissionYear())
                .graduationYearExpected(profile.getGraduationYearExpected())
                .academicYear(academicYear)
                .totalSubjects(subjectsCount)
                .masteredTopics(resolvedTopics)        // weak topics brought back above the remediation threshold
                .totalTopics(weakTopics.size())        // weak topics ever identified
                .pendingTasksCount(pendingTasksCount)
                .totalAdvisoryPoints(points)
                .pointsTarget(pointsTarget)
                .pointsProgressPercentage(progressPct)
                .radarSkills(radarSkills)
                .improvementAreas(improvementDtos)
                .upcomingTasks(taskDtos)
                .opportunities(oppDtos)
                .recentActivities(activityDtos)
                .build();
    }

    private List<SubjectSkillDto> radarSkillsFor(StudentProfile profile) {
        if (profile.getCurrentSemester() == null) return List.of();
        try {
            String username = profile.getUser() != null ? profile.getUser().getUsername() : null;
            StudentTranscriptDto transcript = studentAcademicService.getTranscript(username, profile.getId(), profile.getCurrentSemester());
            if (transcript == null || transcript.getCourses() == null) return List.of();
            return transcript.getCourses().stream()
                    .filter(c -> c.getOverallPercentage() != null)
                    .map(c -> SubjectSkillDto.builder()
                            .subject(c.getSubjectCode() != null ? c.getSubjectCode() : c.getSubjectName())
                            .studentScore(Math.round(c.getOverallPercentage() * 10.0) / 10.0)
                            .departmentAverage(null)
                            .fullMark(100.0)
                            .build())
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("Could not build skill radar for student {}: {}", profile.getId(), e.getMessage());
            return List.of();
        }
    }

    private static OpportunityDto toOpportunity(LearningOpportunity op, Double matchScore) {
        return OpportunityDto.builder()
                .id(op.getId())
                .title(op.getTitle())
                .provider(op.getProvider())
                .badge(op.getBadgeText())
                .domain(op.getDomain())
                .matchScore(matchScore)
                .externalUrl(op.getExternalUrl())
                .deadline(op.getDeadlineStr())
                .points(op.getAdvisoryPointsReward())
                .build();
    }

    private static String formatDue(AssignedMicroTask t, LocalDate today) {
        if (t.getDueDate() == null) {
            return t.getDueTimeStr() != null ? t.getDueTimeStr() : "No due date";
        }
        long days = ChronoUnit.DAYS.between(today, t.getDueDate());
        if (days < 0) return "Overdue since " + t.getDueDate().format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH));
        if (days == 0) return "Due today";
        if (days == 1) return "Due tomorrow";
        return "Due " + t.getDueDate().format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH));
    }

    private static String timeAgo(LocalDateTime when) {
        if (when == null) return "";
        Duration d = Duration.between(when, LocalDateTime.now());
        if (d.isNegative() || d.toMinutes() < 1) return "Just now";
        if (d.toMinutes() < 60) return d.toMinutes() + " min ago";
        if (d.toHours() < 24) return d.toHours() + " h ago";
        if (d.toDays() == 1) return "Yesterday";
        if (d.toDays() < 30) return d.toDays() + " days ago";
        return when.toLocalDate().format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH));
    }
}
