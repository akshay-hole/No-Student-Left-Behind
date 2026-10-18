package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.dto.*;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.*;
import com.no_student_left_behind.backend.service.DashboardService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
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

    @Override
    @Transactional(readOnly = true)
    public DashboardSummaryDto getStudentDashboard(Long studentProfileId) {
        StudentProfile profile = null;
        if (studentProfileId != null) {
            profile = studentProfileRepository.findById(studentProfileId).orElse(null);
        }

        if (profile == null) {
            // Fallback to primary demo student (e.g. rollNumber '23CS1042' Ananya Sharma)
            profile = studentProfileRepository.findByRollNumber("23CS1042")
                    .orElseGet(() -> studentProfileRepository.findAll().stream().findFirst().orElse(null));
        }

        if (profile == null) {
            return buildFallbackDashboardDto();
        }

        return buildDashboardForProfile(profile);
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardSummaryDto getDashboardByUsername(String username) {
        Optional<StudentProfile> profileOpt = studentProfileRepository.findByUserUsername(username);
        return profileOpt.map(this::buildDashboardForProfile).orElseGet(this::buildFallbackDashboardDto);
    }

    private DashboardSummaryDto buildDashboardForProfile(StudentProfile profile) {
        User user = profile.getUser();
        String studentName = user != null ? (user.getFirstName() + " " + user.getLastName()) : "Ananya Sharma";

        // Pending tasks
        List<AssignedMicroTask> tasks = microTaskRepository.findByStudentProfileIdOrderByDueDateAsc(profile.getId());
        int pendingTasksCount = (int) tasks.stream().filter(t -> !"COMPLETED".equalsIgnoreCase(t.getStatus())).count();

        List<TaskDto> taskDtos = tasks.stream().map(t -> TaskDto.builder()
                .id(t.getId())
                .title(t.getTitle())
                .subject(t.getSubject() != null ? t.getSubject().getSubjectName() : "Core Computer Science")
                .dueTime(t.getDueTimeStr() != null ? t.getDueTimeStr() : "Today, 5:00 PM")
                .priority(t.getPriority())
                .status(t.getStatus())
                .points(t.getPointsReward())
                .build()).collect(Collectors.toList());

        // Weak topics / Improvement areas
        List<StudentWeakTopic> weakTopics = weakTopicRepository.findByStudentProfileId(profile.getId());
        List<ImprovementAreaDto> improvementDtos = weakTopics.stream().map(w -> ImprovementAreaDto.builder()
                .id(w.getId())
                .title(w.getTopic() != null ? w.getTopic().getTopicName() : "Virtual Memory Paging")
                .subject(w.getSubject() != null ? w.getSubject().getSubjectName() : "Operating Systems")
                .score(w.getMasteryScore())
                .severity(w.getSeverity())
                .rootCause(w.getRootCauseSummary())
                .prerequisiteTopic(w.getTopic() != null && w.getTopic().getPrerequisiteTopic() != null 
                        ? w.getTopic().getPrerequisiteTopic().getTopicName() : "Pointers & Memory Allocation (SE)")
                .isResolved(w.getIsResolved())
                .build()).collect(Collectors.toList());

        // Opportunities
        List<StudentOpportunityRecommendation> recs = recommendationRepository.findByStudentProfileIdOrderByMatchScoreDesc(profile.getId());
        List<OpportunityDto> oppDtos;
        if (!recs.isEmpty()) {
            oppDtos = recs.stream().map(r -> {
                LearningOpportunity op = r.getOpportunity();
                return OpportunityDto.builder()
                        .id(op.getId())
                        .title(op.getTitle())
                        .provider(op.getProvider())
                        .badge(op.getBadgeText())
                        .domain(op.getDomain())
                        .matchScore(r.getMatchScore())
                        .externalUrl(op.getExternalUrl())
                        .deadline(op.getDeadlineStr())
                        .points(op.getAdvisoryPointsReward())
                        .build();
            }).collect(Collectors.toList());
        } else {
            List<LearningOpportunity> allOps = opportunityRepository.findByIsActiveTrue();
            oppDtos = allOps.stream().map(op -> OpportunityDto.builder()
                    .id(op.getId())
                    .title(op.getTitle())
                    .provider(op.getProvider())
                    .badge(op.getBadgeText())
                    .domain(op.getDomain())
                    .matchScore(92.0)
                    .externalUrl(op.getExternalUrl())
                    .deadline(op.getDeadlineStr())
                    .points(op.getAdvisoryPointsReward())
                    .build()).collect(Collectors.toList());
        }

        // Recent Activity
        List<AdvisoryPointsLedger> ledger = pointsLedgerRepository.findByStudentProfileIdOrderByRecordedAtDesc(profile.getId());
        List<ActivityDto> activityDtos = ledger.stream().limit(5).map(l -> ActivityDto.builder()
                .id(l.getId())
                .title(l.getActivityType().replace("_", " "))
                .description(l.getDescription())
                .timeAgo("Recently")
                .points(l.getPointsDelta())
                .type(l.getActivityType())
                .build()).collect(Collectors.toList());

        // Radar skills
        List<SubjectSkillDto> radarSkills = getRadarSkillsForProfile(profile);

        boolean isNewStudent = weakTopics.isEmpty();
        int points = profile.getTotalAdvisoryPoints() != null && profile.getTotalAdvisoryPoints() > 0 
                ? (isNewStudent && profile.getTotalAdvisoryPoints() == 680 ? 100 : profile.getTotalAdvisoryPoints())
                : (isNewStudent ? 100 : 680);
        int pointsTarget = 1000;
        double progressPct = ((double) points / pointsTarget) * 100.0;

        int masteredTopics = isNewStudent ? 0 : 24;
        int totalTopics = 24;
        int activeTasksCount = tasks.isEmpty() ? 3 : pendingTasksCount;

        return DashboardSummaryDto.builder()
                .studentName(studentName)
                .rollNumber(profile.getRollNumber())
                .department(profile.getBranch())
                .yearCode(profile.getCurrentYearCode())
                .academicYearLabel(profile.getCurrentYearCode() + " 2025-26")
                .currentDateBadge("TODAY, ACTIVE SESSION")
                .totalSubjects(6)
                .masteredTopics(masteredTopics)
                .totalTopics(totalTopics)
                .pendingTasksCount(activeTasksCount)
                .totalAdvisoryPoints(points)
                .pointsTarget(pointsTarget)
                .pointsProgressPercentage(progressPct)
                .radarSkills(radarSkills)
                .improvementAreas(improvementDtos) // Strictly real: empty if no weak topics yet
                .upcomingTasks(taskDtos.isEmpty() ? getInitialTasksForProfile(profile) : taskDtos)
                .opportunities(oppDtos.isEmpty() ? getCuratedOpportunities() : oppDtos)
                .recentActivities(activityDtos.isEmpty() ? getInitialActivitiesForProfile(profile) : activityDtos)
                .build();
    }

    private DashboardSummaryDto buildFallbackDashboardDto() {
        return DashboardSummaryDto.builder()
                .studentName("Ananya Sharma")
                .rollNumber("23CS1042")
                .department("Computer Science & Engineering")
                .yearCode("TE")
                .academicYearLabel("TE 2025-26")
                .currentDateBadge("TODAY, ACTIVE SESSION")
                .totalSubjects(6)
                .masteredTopics(24)
                .totalTopics(36)
                .pendingTasksCount(4)
                .totalAdvisoryPoints(680)
                .pointsTarget(1000)
                .pointsProgressPercentage(68.0)
                .radarSkills(getCuratedRadarSkills())
                .improvementAreas(getCuratedImprovementAreas())
                .upcomingTasks(getCuratedTasks())
                .opportunities(getCuratedOpportunities())
                .recentActivities(getCuratedActivities())
                .build();
    }

    private List<SubjectSkillDto> getRadarSkillsForProfile(StudentProfile profile) {
        String year = profile.getCurrentYearCode() != null ? profile.getCurrentYearCode().toUpperCase() : "FE";
        String branch = profile.getBranch() != null ? profile.getBranch().toLowerCase() : "";

        if ("FE".equalsIgnoreCase(year)) {
            return List.of(
                    SubjectSkillDto.builder().subject("Eng Mathematics").studentScore(0.0).departmentAverage(68.0).fullMark(100.0).build(),
                    SubjectSkillDto.builder().subject("Eng Physics").studentScore(0.0).departmentAverage(65.0).fullMark(100.0).build(),
                    SubjectSkillDto.builder().subject("Basic Electronics").studentScore(0.0).departmentAverage(60.0).fullMark(100.0).build(),
                    SubjectSkillDto.builder().subject("Programming Logic").studentScore(0.0).departmentAverage(70.0).fullMark(100.0).build(),
                    SubjectSkillDto.builder().subject("Eng Mechanics").studentScore(0.0).departmentAverage(62.0).fullMark(100.0).build(),
                    SubjectSkillDto.builder().subject("Engineering Graphics").studentScore(0.0).departmentAverage(64.0).fullMark(100.0).build()
            );
        }

        if (branch.contains("robot") || branch.contains("mech") || branch.contains("auto")) {
            return List.of(
                    SubjectSkillDto.builder().subject("Kinematics & Dynamics").studentScore(0.0).departmentAverage(65.0).fullMark(100.0).build(),
                    SubjectSkillDto.builder().subject("Embedded Systems").studentScore(0.0).departmentAverage(68.0).fullMark(100.0).build(),
                    SubjectSkillDto.builder().subject("Sensors & Actuators").studentScore(0.0).departmentAverage(62.0).fullMark(100.0).build(),
                    SubjectSkillDto.builder().subject("Control Systems").studentScore(0.0).departmentAverage(60.0).fullMark(100.0).build(),
                    SubjectSkillDto.builder().subject("Robotics Programming").studentScore(0.0).departmentAverage(70.0).fullMark(100.0).build(),
                    SubjectSkillDto.builder().subject("Industrial Automation").studentScore(0.0).departmentAverage(64.0).fullMark(100.0).build()
            );
        }

        return getCuratedRadarSkills();
    }

    private List<TaskDto> getInitialTasksForProfile(StudentProfile profile) {
        String branch = profile.getBranch() != null ? profile.getBranch() : "Engineering";
        String year = profile.getCurrentYearCode() != null ? profile.getCurrentYearCode() : "FE";

        return List.of(
                TaskDto.builder().id(101L).title("Complete " + year + " Baseline Diagnostic Quiz").subject(branch).dueTime("Today, 6:00 PM").priority("HIGH").status("PENDING").points(50).build(),
                TaskDto.builder().id(102L).title("Review " + branch + " 4-Year Academic Blueprint").subject(branch).dueTime("Tomorrow, 11:59 PM").priority("MEDIUM").status("PENDING").points(30).build(),
                TaskDto.builder().id(103L).title("Verify " + year + " Curriculum Prerequisites").subject("Academic Office").dueTime("This Weekend").priority("LOW").status("PENDING").points(20).build()
        );
    }

    private List<ActivityDto> getInitialActivitiesForProfile(StudentProfile profile) {
        return List.of(
                ActivityDto.builder().id(1L).title("Institutional Enrollment Verified").description("Admitted to " + (profile.getBranch() != null ? profile.getBranch() : "Engineering") + " (" + profile.getCurrentYearCode() + ") with 4-year longitudinal tracking enabled.").timeAgo("Today").points(100).type("ENROLLMENT_BONUS").build()
        );
    }

    private List<SubjectSkillDto> getCuratedRadarSkills() {
        return List.of(
                SubjectSkillDto.builder().subject("DSA").studentScore(78.0).departmentAverage(65.0).fullMark(100.0).build(),
                SubjectSkillDto.builder().subject("DBMS").studentScore(62.0).departmentAverage(70.0).fullMark(100.0).build(),
                SubjectSkillDto.builder().subject("OS").studentScore(71.0).departmentAverage(68.0).fullMark(100.0).build(),
                SubjectSkillDto.builder().subject("CN").studentScore(55.0).departmentAverage(62.0).fullMark(100.0).build(),
                SubjectSkillDto.builder().subject("Math").studentScore(66.0).departmentAverage(72.0).fullMark(100.0).build(),
                SubjectSkillDto.builder().subject("Problem Solving").studentScore(82.0).departmentAverage(60.0).fullMark(100.0).build()
        );
    }

    private List<ImprovementAreaDto> getCuratedImprovementAreas() {
        return List.of(
                ImprovementAreaDto.builder().id(1L).title("Virtual Memory & Paging").subject("Operating Systems").score(42.0).severity("HIGH").rootCause("Pointer offset calculation gaps from SE Data Structures").prerequisiteTopic("Pointers & Dynamic Allocation (SE)").isResolved(false).build(),
                ImprovementAreaDto.builder().id(2L).title("Dynamic Memory Allocation").subject("Data Structures & Algorithms").score(48.0).severity("HIGH").rootCause("Heap fragmentation & realloc mechanics").prerequisiteTopic("C/C++ Memory Model").isResolved(false).build(),
                ImprovementAreaDto.builder().id(3L).title("Deadlock Avoidance & Banker's Algorithm").subject("Operating Systems").score(52.0).severity("MEDIUM").rootCause("Resource-allocation matrix analysis").prerequisiteTopic("Process Synchronization").isResolved(false).build(),
                ImprovementAreaDto.builder().id(4L).title("Cache Locality & Optimization").subject("Computer Architecture").score(58.0).severity("MEDIUM").rootCause("Matrix stride order cache miss effects").prerequisiteTopic("Memory Hierarchy").isResolved(false).build()
        );
    }

    private List<TaskDto> getCuratedTasks() {
        return List.of(
                TaskDto.builder().id(1L).title("Complete Virtual Memory diagnostic quiz").subject("Operating Systems").dueTime("Today, 5:00 PM").priority("HIGH").status("PENDING").points(50).build(),
                TaskDto.builder().id(2L).title("Review B-Tree indexing in DBMS Module 3").subject("Database Systems").dueTime("Tomorrow, 11:59 PM").priority("MEDIUM").status("PENDING").points(35).build(),
                TaskDto.builder().id(3L).title("Solve 3 LeetCode problems on Dynamic Programming").subject("Problem Solving").dueTime("15 Nov, 8:00 PM").priority("MEDIUM").status("PENDING").points(45).build(),
                TaskDto.builder().id(4L).title("Submit Computer Networks TCP/IP handshake lab").subject("Computer Networks").dueTime("16 Nov, 5:00 PM").priority("LOW").status("PENDING").points(30).build()
        );
    }

    private List<OpportunityDto> getCuratedOpportunities() {
        return List.of(
                OpportunityDto.builder().id(1L).title("NPTEL: Advanced Operating Systems & Kernel Design").provider("NPTEL (IIT Madras)").badge("FREE ENROLLMENT").domain("Systems & Infrastructure").matchScore(96.0).externalUrl("https://nptel.ac.in").deadline("Closes Nov 28, 2025").points(100).build(),
                OpportunityDto.builder().id(2L).title("Microsoft Certified: Azure Fundamentals (AZ-900)").provider("Microsoft").badge("50% STUDENT VOUCHER").domain("Cloud Architecture").matchScore(92.0).externalUrl("https://learn.microsoft.com").deadline("Closes Dec 10, 2025").points(120).build(),
                OpportunityDto.builder().id(3L).title("Google Cloud Career Practitioner Track 2025").provider("Google Cloud").badge("FACULTY SPONSORED").domain("Distributed Systems").matchScore(89.0).externalUrl("https://cloud.google.com").deadline("Closes Dec 15, 2025").points(150).build()
        );
    }

    private List<ActivityDto> getCuratedActivities() {
        return List.of(
                ActivityDto.builder().id(1L).title("Micro Task Completed").description("Solved 'Page Replacement Algorithms Simulation' (+50 points)").timeAgo("2 hours ago").points(50).type("MICRO_TASK_COMPLETION").build(),
                ActivityDto.builder().id(2L).title("Re-assessment Passed").description("Retook Pointers & References diagnostic (+75 points)").timeAgo("Yesterday").points(75).type("REASSESSMENT_IMPROVEMENT").build(),
                ActivityDto.builder().id(3L).title("Certification Track Enrolled").description("Enrolled in NPTEL Advanced Operating Systems (+100 points)").timeAgo("3 days ago").points(100).type("OPPORTUNITY_ENROLL").build()
        );
    }
}
