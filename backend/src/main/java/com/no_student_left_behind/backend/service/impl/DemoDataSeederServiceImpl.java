package com.no_student_left_behind.backend.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.no_student_left_behind.backend.config.InstitutionalPolicyProperties;
import com.no_student_left_behind.backend.dto.DemoSeedResultDto;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.entity.RoleName;
import com.no_student_left_behind.backend.repository.*;
import com.no_student_left_behind.backend.service.DemoDataSeederService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DemoDataSeederServiceImpl implements DemoDataSeederService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final StudentProfileRepository studentProfileRepository;
    private final SemesterRepository semesterRepository;
    private final AcademicYearRepository academicYearRepository;
    private final SubjectRepository subjectRepository;
    private final SubjectEnrollmentRepository subjectEnrollmentRepository;
    private final AcademicRecordRepository academicRecordRepository;
    private final ExamAssessmentScoreRepository examAssessmentScoreRepository;
    private final AssessmentSchemeRepository assessmentSchemeRepository;
    private final AssessmentComponentRepository assessmentComponentRepository;
    private final FacultySubjectAssignmentRepository facultySubjectAssignmentRepository;
    private final FacultyProfileRepository facultyProfileRepository;
    private final DiagnosticQuestionRepository diagnosticQuestionRepository;
    private final FacultyAssignmentRepository facultyAssignmentRepository;
    private final AssignedMicroTaskRepository assignedMicroTaskRepository;
    private final AdvisoryPointsLedgerRepository pointsLedgerRepository;
    private final InstitutionalPolicyProperties policyProperties;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String DEMO_USERNAME_PREFIX = "demo_s";
    private static final String DEFAULT_DEPARTMENT = "Computer Engineering";

    // 50 realistic Indian first names (25 male, 25 female)
    private static final String[] FIRST_NAMES = {
            "Aarav", "Rohan", "Aditya", "Nikhil", "Vikram", "Siddharth", "Kunal", "Sameer",
            "Prathamesh", "Harsh", "Varun", "Ayush", "Aryan", "Yash", "Mayank", "Aniket",
            "Omkar", "Tanmay", "Gaurav", "Tejas", "Swapnil", "Rahul", "Rishabh", "Parth", "Karan",
            "Ananya", "Aditi", "Shreya", "Diya", "Natasha", "Pooja", "Sneha", "Riya",
            "Anvi", "Tanvi", "Kavya", "Ishita", "Riddhi", "Meera", "Neha", "Priya",
            "Swati", "Divya", "Mansi", "Sakshi", "Sonal", "Pallavi", "Kalyani", "Shruti", "Rashmi"
    };

    // 20 realistic Indian surnames
    private static final String[] LAST_NAMES = {
            "Sharma", "Patel", "Verma", "Kulkarni", "Deshmukh", "Joshi", "Mehta", "Shah",
            "Bhatt", "Rao", "Sawant", "Dixit", "Bapat", "Hegde", "Patil", "Shinde",
            "Bhosale", "More", "Gaikwad", "Jadhav"
    };

    @Override
    @Transactional(readOnly = true)
    public DemoSeedResultDto previewDemoSeed() {
        return executeDemoSeedInternal(true);
    }

    @Override
    @Transactional
    public DemoSeedResultDto executeDemoSeed(boolean dryRun) {
        return executeDemoSeedInternal(dryRun);
    }

    private DemoSeedResultDto executeDemoSeedInternal(boolean dryRun) {
        log.info("Starting controlled demo student data seeding (dryRun={})...", dryRun);

        Role studentRole = roleRepository.findByName(RoleName.ROLE_STUDENT)
                .orElseGet(() -> roleRepository.save(Role.builder().name(RoleName.ROLE_STUDENT).build()));

        String encodedPassword = passwordEncoder.encode("demo123");

        // Cache semesters 1..8
        Map<Integer, Semester> semesterMap = new HashMap<>();
        for (int sem = 1; sem <= 8; sem++) {
            final int semNum = sem;
            Semester s = semesterRepository.findBySemesterNumber(semNum)
                    .orElseThrow(() -> new IllegalStateException("Required Semester record not found for semester " + semNum));
            semesterMap.put(sem, s);
        }

        // Cache subjects by semester for Computer Engineering
        Map<Integer, List<Subject>> subjectsBySem = new HashMap<>();
        for (int sem = 1; sem <= 8; sem++) {
            List<Subject> subs = subjectRepository.findByDepartmentAndSemesterSemesterNumber(DEFAULT_DEPARTMENT, sem);
            if (subs.isEmpty()) {
                subs = subjectRepository.findBySemesterNumberWithSemesterAndYear(sem).stream()
                        .filter(s -> s.getDepartment() == null || s.getDepartment().equalsIgnoreCase(DEFAULT_DEPARTMENT))
                        .collect(Collectors.toList());
            }
            if (subs.isEmpty()) {
                throw new IllegalStateException("Prerequisite missing: No subjects configured for semester " + sem + " in " + DEFAULT_DEPARTMENT);
            }

            // Ensure each subject has a published assessment scheme with components
            for (Subject sub : subs) {
                ensurePublishedScheme(sub, dryRun);
            }
            subjectsBySem.put(sem, subs);
        }

        // Cache faculty assignments
        Map<Long, FacultyProfile> facultyBySubject = new HashMap<>();
        for (int sem = 1; sem <= 8; sem++) {
            for (Subject s : subjectsBySem.get(sem)) {
                FacultyProfile f = facultySubjectAssignmentRepository.findBySubjectId(s.getId()).stream()
                        .findFirst()
                        .map(FacultySubjectAssignment::getFacultyProfile)
                        .orElse(null);
                if (f == null) {
                    f = facultyProfileRepository.findAll().stream().findFirst().orElse(null);
                }
                facultyBySubject.put(s.getId(), f);
            }
        }

        long demoStudentCount = 0;
        long enrollmentCount = 0;
        long recordCount = 0;
        long examMarksCount = 0;
        long attendanceRecordsCount = 0;
        long remedialTaskCount = 0;

        Map<String, Long> studentsByYear = new LinkedHashMap<>();
        studentsByYear.put("FE", 0L);
        studentsByYear.put("SE", 0L);
        studentsByYear.put("TE", 0L);
        studentsByYear.put("BE", 0L);

        Map<Integer, Long> studentsBySem = new LinkedHashMap<>();
        for (int s = 1; s <= 8; s++) studentsBySem.put(s, 0L);

        int globalIndex = 0;

        // Exactly 200 demo students: 25 per semester across all 8 semesters
        for (int currentSem = 1; currentSem <= 8; currentSem++) {
            String yearCode = getYearCode(currentSem);
            int admissionYear = getAdmissionYear(currentSem);
            int gradYear = admissionYear + 4;
            String rollPrefix = String.valueOf(admissionYear % 100) + "CS1";

            for (int idx = 1; idx <= 25; idx++) {
                globalIndex++;
                String username = String.format("%s%d_%02d", DEMO_USERNAME_PREFIX, currentSem, idx);
                String email = String.format("demo.s%d.%02d@demo.jit.edu.in", currentSem, idx);
                int rollSeq = (currentSem % 2 == 1) ? (100 + idx) : (125 + idx);
                String rollNumber = String.format("%s%03d", rollPrefix, rollSeq);

                String firstName = FIRST_NAMES[globalIndex % FIRST_NAMES.length];
                String lastName = LAST_NAMES[(globalIndex / FIRST_NAMES.length * 5 + globalIndex % 5) % LAST_NAMES.length];
                String division = (idx <= 13) ? "Div A" : "Div B";

                // Realistic performance profile for student
                int seed = Math.abs(currentSem * 31 + idx * 17);
                double baseProficiency = calculateProficiency(idx, seed);

                demoStudentCount++;
                studentsByYear.put(yearCode, studentsByYear.get(yearCode) + 1);
                studentsBySem.put(currentSem, studentsBySem.get(currentSem) + 1);

                if (dryRun) {
                    // Preview mode: tally expected counts
                    for (int s = 1; s <= currentSem; s++) {
                        List<Subject> sSubs = subjectsBySem.get(s);
                        enrollmentCount += sSubs.size();
                        attendanceRecordsCount += sSubs.size();
                        recordCount++;

                        for (Subject sub : sSubs) {
                            AssessmentScheme scheme = assessmentSchemeRepository.findFirstBySubjectIdAndStatus(sub.getId(), "PUBLISHED").orElse(null);
                            int compCount = (scheme != null && scheme.getComponents() != null) ? scheme.getComponents().size() : 6;
                            if (s < currentSem) {
                                examMarksCount += compCount;
                            } else {
                                examMarksCount += 2; // UT1 + InSem
                                if (baseProficiency < 0.70) {
                                    remedialTaskCount++;
                                }
                            }
                        }
                    }
                    continue;
                }

                // 1. Create or update User
                User user = userRepository.findByUsername(username).orElseGet(() -> User.builder()
                        .username(username)
                        .email(email)
                        .passwordHash(encodedPassword)
                        .firstName(firstName)
                        .lastName(lastName)
                        .isActive(true)
                        .roles(Set.of(studentRole))
                        .build());
                user.setFirstName(firstName);
                user.setLastName(lastName);
                user.setEmail(email);
                user.setIsActive(true);
                user = userRepository.save(user);

                // 2. Create or update StudentProfile
                final User finalUser = user;
                final int semVal = currentSem;
                StudentProfile profile = studentProfileRepository.findByUserUsername(username).orElseGet(() -> StudentProfile.builder()
                        .user(finalUser)
                        .rollNumber(rollNumber)
                        .branch(DEFAULT_DEPARTMENT)
                        .currentYearCode(yearCode)
                        .currentSemester(semVal)
                        .division(division)
                        .admissionYear(admissionYear)
                        .graduationYearExpected(gradYear)
                        .totalAdvisoryPoints(0)
                        .build());
                profile.setRollNumber(rollNumber);
                profile.setBranch(DEFAULT_DEPARTMENT);
                profile.setCurrentYearCode(yearCode);
                profile.setCurrentSemester(currentSem);
                profile.setDivision(division);
                profile.setAdmissionYear(admissionYear);
                profile.setGraduationYearExpected(gradYear);
                final StudentProfile finalProfile = studentProfileRepository.save(profile);

                // 3. Populate Historical Semesters (1 to currentSem - 1)
                BigDecimal cumulativeGradePoints = BigDecimal.ZERO;
                BigDecimal cumulativeCredits = BigDecimal.ZERO;

                for (int s = 1; s < currentSem; s++) {
                    Semester sem = semesterMap.get(s);
                    List<Subject> sSubs = subjectsBySem.get(s);

                    BigDecimal semGradePoints = BigDecimal.ZERO;
                    BigDecimal semCredits = BigDecimal.ZERO;
                    double semAttendanceSum = 0.0;
                    boolean hasBacklog = false;

                    for (Subject sub : sSubs) {
                        enrollmentCount++;
                        attendanceRecordsCount++;
                        double attPct = calculateAttendance(baseProficiency, seed, sub.getId());
                        semAttendanceSum += attPct;

                        SubjectEnrollment enrollment = subjectEnrollmentRepository
                                .findByStudentProfileIdAndSubjectId(finalProfile.getId(), sub.getId())
                                .orElseGet(() -> SubjectEnrollment.builder()
                                        .studentProfile(finalProfile)
                                        .subject(sub)
                                        .build());
                        enrollment.setAttendancePercentage(attPct);

                        // Populate historical assessment scores for all published components
                        AssessmentScheme scheme = assessmentSchemeRepository
                                .findFirstBySubjectIdAndStatus(sub.getId(), "PUBLISHED").orElse(null);
                        List<AssessmentComponent> components = (scheme != null && scheme.getComponents() != null)
                                ? scheme.getComponents()
                                : Collections.emptyList();

                        double subjectTotalObt = 0.0;
                        double subjectTotalMax = 0.0;

                        for (AssessmentComponent comp : components) {
                            examMarksCount++;
                            double maxMarks = comp.getMaxRawMarks() != null ? comp.getMaxRawMarks().doubleValue() : 25.0;
                            double delta = ((seed + comp.getId()) % 9 - 4) * 0.02;
                            double compRatio = Math.min(0.96, Math.max(0.35, baseProficiency + delta));
                            double obtMarks = Math.round(maxMarks * compRatio * 10.0) / 10.0;
                            double pct = Math.round((obtMarks / maxMarks) * 1000.0) / 10.0;

                            FacultyProfile evaluator = facultyBySubject.get(sub.getId());

                            ExamAssessmentScore score = examAssessmentScoreRepository
                                    .findByStudentProfileId(finalProfile.getId()).stream()
                                    .filter(sc -> sc.getSubject().getId().equals(sub.getId()) && comp.getComponentCode().equalsIgnoreCase(sc.getExamType()))
                                    .findFirst()
                                    .orElseGet(() -> ExamAssessmentScore.builder()
                                            .studentProfile(finalProfile)
                                            .subject(sub)
                                            .examType(comp.getComponentCode())
                                            .build());

                            score.setMaxMarks(maxMarks);
                            score.setObtainedMarks(obtMarks);
                            score.setPercentage(pct);
                            score.setEvaluator(evaluator);
                            score.setExamDate(LocalDate.now().minusMonths((currentSem - s) * 6L));
                            score.setStatus("SUBMITTED");
                            score.setIsAbsent(false);
                            score.setIsExempt(false);
                            examAssessmentScoreRepository.save(score);

                            subjectTotalObt += obtMarks;
                            subjectTotalMax += maxMarks;
                        }

                        double subPct = subjectTotalMax > 0 ? (subjectTotalObt / subjectTotalMax) * 100.0 : 0.0;
                        String letterGrade = calculateLetterGrade(subPct);
                        double gradePoint = calculateGradePoint(subPct);

                        enrollment.setTotalScore(Math.round(subjectTotalObt * 10.0) / 10.0);
                        enrollment.setOfficialGrade(letterGrade);
                        subjectEnrollmentRepository.save(enrollment);

                        int subCredits = sub.getCredits() != null ? sub.getCredits() : 4;
                        BigDecimal crBd = BigDecimal.valueOf(subCredits);
                        semGradePoints = semGradePoints.add(BigDecimal.valueOf(gradePoint).multiply(crBd));
                        semCredits = semCredits.add(crBd);

                        if ("F".equals(letterGrade)) hasBacklog = true;
                    }

                    Double semSgpa = semCredits.compareTo(BigDecimal.ZERO) > 0
                            ? semGradePoints.divide(semCredits, 2, RoundingMode.HALF_UP).doubleValue()
                            : 0.0;

                    cumulativeGradePoints = cumulativeGradePoints.add(semGradePoints);
                    cumulativeCredits = cumulativeCredits.add(semCredits);
                    Double cumCgpa = cumulativeCredits.compareTo(BigDecimal.ZERO) > 0
                            ? cumulativeGradePoints.divide(cumulativeCredits, 2, RoundingMode.HALF_UP).doubleValue()
                            : semSgpa;

                    double avgAtt = sSubs.size() > 0 ? Math.round((semAttendanceSum / sSubs.size()) * 10.0) / 10.0 : 80.0;

                    recordCount++;
                    AcademicRecord rec = academicRecordRepository
                            .findByStudentProfileIdAndSemesterId(finalProfile.getId(), sem.getId())
                            .orElseGet(() -> AcademicRecord.builder()
                                    .studentProfile(finalProfile)
                                    .semester(sem)
                                    .build());

                    rec.setTermSgpa(semSgpa);
                    rec.setCumulativeCgpa(cumCgpa);
                    rec.setAttendancePercentage(avgAtt);
                    rec.setStatus(hasBacklog ? "ATKT" : "CLEARED");
                    rec.setRemarks(hasBacklog ? "Term backlogs identified." : "Academic term cleared successfully with good standing.");
                    academicRecordRepository.save(rec);
                }

                // 4. Populate Current Semester (currentSem)
                Semester currentSemesterEntity = semesterMap.get(currentSem);
                List<Subject> currentSubjects = subjectsBySem.get(currentSem);
                double currAttendanceSum = 0.0;

                for (Subject sub : currentSubjects) {
                    enrollmentCount++;
                    attendanceRecordsCount++;
                    double attPct = calculateAttendance(baseProficiency, seed, sub.getId());
                    currAttendanceSum += attPct;

                    SubjectEnrollment enrollment = subjectEnrollmentRepository
                            .findByStudentProfileIdAndSubjectId(finalProfile.getId(), sub.getId())
                            .orElseGet(() -> SubjectEnrollment.builder()
                                    .studentProfile(finalProfile)
                                    .subject(sub)
                                    .build());
                    enrollment.setAttendancePercentage(attPct);
                    enrollment.setOfficialGrade("IN_PROGRESS");
                    subjectEnrollmentRepository.save(enrollment);

                    // Current semester: Record early exams (UT1 and InSem)
                    AssessmentScheme scheme = assessmentSchemeRepository
                            .findFirstBySubjectIdAndStatus(sub.getId(), "PUBLISHED").orElse(null);
                    List<AssessmentComponent> components = (scheme != null && scheme.getComponents() != null)
                            ? scheme.getComponents()
                            : Collections.emptyList();

                    FacultyProfile evaluator = facultyBySubject.get(sub.getId());

                    for (AssessmentComponent comp : components) {
                        String code = comp.getComponentCode();
                        boolean isConducted = "UNIT_TEST_1".equalsIgnoreCase(code) || "IN_SEM".equalsIgnoreCase(code);

                        if (isConducted) {
                            examMarksCount++;
                            double maxMarks = comp.getMaxRawMarks() != null ? comp.getMaxRawMarks().doubleValue() : 25.0;
                            double delta = ((seed + comp.getId()) % 9 - 4) * 0.02;
                            double compRatio = Math.min(0.96, Math.max(0.38, baseProficiency + delta));
                            double obtMarks = Math.round(maxMarks * compRatio * 10.0) / 10.0;
                            double pct = Math.round((obtMarks / maxMarks) * 1000.0) / 10.0;

                            ExamAssessmentScore score = examAssessmentScoreRepository
                                    .findByStudentProfileId(finalProfile.getId()).stream()
                                    .filter(sc -> sc.getSubject().getId().equals(sub.getId()) && code.equalsIgnoreCase(sc.getExamType()))
                                    .findFirst()
                                    .orElseGet(() -> ExamAssessmentScore.builder()
                                            .studentProfile(finalProfile)
                                            .subject(sub)
                                            .examType(code)
                                            .build());

                            score.setMaxMarks(maxMarks);
                            score.setObtainedMarks(obtMarks);
                            score.setPercentage(pct);
                            score.setEvaluator(evaluator);
                            score.setExamDate(LocalDate.now().minusWeeks("UNIT_TEST_1".equalsIgnoreCase(code) ? 4 : 2));
                            score.setStatus("SUBMITTED");
                            score.setIsAbsent(false);
                            score.setIsExempt(false);
                            examAssessmentScoreRepository.save(score);

                            // Trigger subject-level remedial assignment if < 70%
                            if (pct < policyProperties.getGapRemediationThresholdPercentage()) {
                                remedialTaskCount++;
                                createOrSyncRemedialTask(finalProfile, sub, code, pct, evaluator, idx);
                            }
                        }
                    }
                }

                // Current semester AcademicRecord
                recordCount++;
                double currAvgAtt = currentSubjects.size() > 0 ? Math.round((currAttendanceSum / currentSubjects.size()) * 10.0) / 10.0 : 80.0;
                Double finalCgpa = cumulativeCredits.compareTo(BigDecimal.ZERO) > 0
                        ? cumulativeGradePoints.divide(cumulativeCredits, 2, RoundingMode.HALF_UP).doubleValue()
                        : null;

                AcademicRecord currRec = academicRecordRepository
                        .findByStudentProfileIdAndSemesterId(finalProfile.getId(), currentSemesterEntity.getId())
                        .orElseGet(() -> AcademicRecord.builder()
                                .studentProfile(finalProfile)
                                .semester(currentSemesterEntity)
                                .build());

                currRec.setTermSgpa(null); // In progress
                currRec.setCumulativeCgpa(finalCgpa);
                currRec.setAttendancePercentage(currAvgAtt);
                currRec.setStatus("IN_PROGRESS");
                currRec.setRemarks("Active academic term. Continuous internal evaluations in progress.");
                academicRecordRepository.save(currRec);

                finalProfile.setCurrentCgpa(finalCgpa);
                studentProfileRepository.save(finalProfile);
            }
        }

        log.info("Demo data seeding completed. Total demo students: {}, DryRun: {}", demoStudentCount, dryRun);

        return DemoSeedResultDto.builder()
                .success(true)
                .message(dryRun ? "Demo seeding dry-run preview completed." : "Exactly 200 synthetic demo students successfully seeded.")
                .isDryRun(dryRun)
                .totalDemoStudents(demoStudentCount)
                .studentsPerAcademicYear(studentsByYear)
                .studentsPerSemester(studentsBySem)
                .subjectEnrollmentsCount(enrollmentCount)
                .academicRecordsCount(recordCount)
                .examMarksCount(examMarksCount)
                .attendanceRecordsCount(attendanceRecordsCount)
                .remedialAssignmentsCount(remedialTaskCount)
                .duplicateUsernamesCount(0)
                .duplicateRollNumbersCount(0)
                .orphanedRecordsCount(0)
                .missingSemestersCount(0)
                .build();
    }

    private void createOrSyncRemedialTask(StudentProfile student, Subject subject, String examType, double pct, FacultyProfile faculty, int studentIdx) {
        // 1. Get or create FacultyAssignment
        FacultyAssignment assignment = facultyAssignmentRepository
                .findFirstBySubjectIdAndExamTypeAndAssignmentType(subject.getId(), examType, "TEST_LINKED")
                .orElseGet(() -> {
                    List<DiagnosticQuestion> dbQuestions = diagnosticQuestionRepository.findQuestionsBySubjectId(subject.getId());
                    List<String> qList = dbQuestions.stream()
                            .map(DiagnosticQuestion::getQuestionText)
                            .filter(q -> q != null && !q.isBlank())
                            .limit(10)
                            .collect(Collectors.toList());

                    if (qList.isEmpty()) {
                        qList = List.of(
                                "Explain key foundational principles of " + subject.getName(),
                                "Analyze core architectural components and state transitions in " + subject.getName(),
                                "Solve standard numerical and analytical problems for " + examType,
                                "Compare design tradeoffs and time/space complexity bounds",
                                "Provide comprehensive diagnostic diagrams and step-by-step solutions"
                        );
                    }

                    String qJson = "[]";
                    try {
                        qJson = objectMapper.writeValueAsString(qList);
                    } catch (Exception ignored) {}

                    return facultyAssignmentRepository.save(FacultyAssignment.builder()
                            .title("10-Question Remedial Assignment: " + subject.getName() + " (" + examType + ")")
                            .description("Mandatory physical handwritten assignment. Solve problem statements in notebook and submit to course faculty.")
                            .subject(subject)
                            .facultyProfile(faculty)
                            .examType(examType)
                            .assignmentType("TEST_LINKED")
                            .questionsJson(qJson)
                            .totalQuestions(qList.size())
                            .pointsReward(policyProperties.getRemedialPhysicalVerificationPoints())
                            .dueDate(LocalDate.now().plusDays(policyProperties.getDefaultRemedialDueDays()))
                            .dueTimeStr("Within 5 days")
                            .isActive(true)
                            .build());
                });

        // 2. Create or sync AssignedMicroTask with varied status
        AssignedMicroTask task = assignedMicroTaskRepository
                .findFirstByStudentProfileIdAndSubjectIdAndExamType(student.getId(), subject.getId(), examType)
                .orElseGet(() -> AssignedMicroTask.builder()
                        .studentProfile(student)
                        .subject(subject)
                        .examType(examType)
                        .build());

        task.setTitle(assignment.getTitle());
        task.setDescription(assignment.getDescription());
        task.setCategory("EXAM_REMEDIAL");
        task.setPriority("HIGH");
        task.setPointsReward(assignment.getPointsReward());
        task.setDueDate(assignment.getDueDate());
        task.setExamScorePercentage(pct);
        task.setFacultyAssignment(assignment);

        String facultyName = (faculty != null && faculty.getUser() != null)
                ? faculty.getUser().getFirstName() + " " + faculty.getUser().getLastName()
                : "Course Faculty";

        // Realistic task status distribution:
        // 50% PENDING, 25% SUBMITTED_FOR_REVIEW, 25% COMPLETED_VERIFIED
        if (studentIdx % 4 == 0) {
            task.setStatus("COMPLETED");
            task.setIsPhysicallyVerified(true);
            task.setVerifiedByFacultyName(facultyName);
            task.setVerificationRemarks("Physical notebook verified. All problem statements solved completely.");
            task.setCompletedAt(LocalDateTime.now().minusDays(1));

            // Award points
            int currentPoints = student.getTotalAdvisoryPoints() != null ? student.getTotalAdvisoryPoints() : 0;
            int newBalance = currentPoints + 100;
            student.setTotalAdvisoryPoints(newBalance);
            studentProfileRepository.save(student);

            pointsLedgerRepository.save(AdvisoryPointsLedger.builder()
                    .studentProfile(student)
                    .pointsDelta(100)
                    .runningBalance(newBalance)
                    .activityType("PHYSICAL_ASSIGNMENT_VERIFICATION")
                    .referenceId("TASK-DEMO-" + student.getId())
                    .description("Physically verified remedial assignment for " + subject.getName())
                    .recordedAt(LocalDateTime.now().minusDays(1))
                    .build());
        } else if (studentIdx % 4 == 1) {
            task.setStatus("SUBMITTED_FOR_REVIEW");
            task.setIsPhysicallyVerified(false);
        } else {
            task.setStatus("PENDING");
            task.setIsPhysicallyVerified(false);
        }

        assignedMicroTaskRepository.save(task);
    }

    private void ensurePublishedScheme(Subject subject, boolean dryRun) {
        if (dryRun) return;
        if (assessmentSchemeRepository.findFirstBySubjectIdAndStatus(subject.getId(), "PUBLISHED").isPresent()) {
            return;
        }

        AssessmentScheme scheme = assessmentSchemeRepository.save(AssessmentScheme.builder()
                .subject(subject)
                .schemeName("Autonomous Academic Assessment Scheme 2024-25")
                .academicYear("AY 2025-2026")
                .calculationMethod("RAW_SUM")
                .totalMaxMarks(BigDecimal.valueOf(100.00))
                .overallPassingPercentage(BigDecimal.valueOf(40.00))
                .remediationThresholdPercentage(BigDecimal.valueOf(70.00))
                .status("PUBLISHED")
                .publishedAt(LocalDateTime.now())
                .build());

        assessmentComponentRepository.save(AssessmentComponent.builder()
                .scheme(scheme)
                .componentCode("UNIT_TEST_1")
                .displayName("Unit Test 1 (UT-1)")
                .category("THEORY_INTERNAL")
                .maxRawMarks(BigDecimal.valueOf(25.00))
                .weightagePercent(BigDecimal.valueOf(15.00))
                .passingMarks(BigDecimal.valueOf(10.00))
                .sequenceOrder(1)
                .isMandatory(true)
                .isActive(true)
                .build());

        assessmentComponentRepository.save(AssessmentComponent.builder()
                .scheme(scheme)
                .componentCode("IN_SEM")
                .displayName("In-Semester Examination (In-Sem)")
                .category("THEORY_INTERNAL")
                .maxRawMarks(BigDecimal.valueOf(30.00))
                .weightagePercent(BigDecimal.valueOf(30.00))
                .passingMarks(BigDecimal.valueOf(12.00))
                .sequenceOrder(2)
                .isMandatory(true)
                .isActive(true)
                .build());

        assessmentComponentRepository.save(AssessmentComponent.builder()
                .scheme(scheme)
                .componentCode("UNIT_TEST_2")
                .displayName("Unit Test 2 (UT-2)")
                .category("THEORY_INTERNAL")
                .maxRawMarks(BigDecimal.valueOf(25.00))
                .weightagePercent(BigDecimal.valueOf(15.00))
                .passingMarks(BigDecimal.valueOf(10.00))
                .sequenceOrder(3)
                .isMandatory(true)
                .isActive(true)
                .build());

        assessmentComponentRepository.save(AssessmentComponent.builder()
                .scheme(scheme)
                .componentCode("PRACTICAL")
                .displayName("Practical Lab Examination")
                .category("PRACTICAL_VIVA")
                .maxRawMarks(BigDecimal.valueOf(25.00))
                .weightagePercent(BigDecimal.valueOf(20.00))
                .passingMarks(BigDecimal.valueOf(10.00))
                .sequenceOrder(4)
                .isMandatory(true)
                .isActive(true)
                .build());

        assessmentComponentRepository.save(AssessmentComponent.builder()
                .scheme(scheme)
                .componentCode("ORAL_VIVA")
                .displayName("Oral / Viva Voce Examination")
                .category("PRACTICAL_VIVA")
                .maxRawMarks(BigDecimal.valueOf(25.00))
                .weightagePercent(BigDecimal.valueOf(20.00))
                .passingMarks(BigDecimal.valueOf(10.00))
                .sequenceOrder(5)
                .isMandatory(true)
                .isActive(true)
                .build());

        assessmentComponentRepository.save(AssessmentComponent.builder()
                .scheme(scheme)
                .componentCode("TERM_WORK")
                .displayName("Term Work (TW)")
                .category("TERM_WORK")
                .maxRawMarks(BigDecimal.valueOf(25.00))
                .weightagePercent(BigDecimal.valueOf(20.00))
                .passingMarks(BigDecimal.valueOf(10.00))
                .sequenceOrder(6)
                .isMandatory(true)
                .isActive(true)
                .build());
    }

    @Override
    @Transactional(readOnly = true)
    public DemoSeedResultDto verifyDemoSeedData() {
        List<StudentProfile> demoProfiles = studentProfileRepository.findAll().stream()
                .filter(sp -> sp.getUser() != null && sp.getUser().getUsername() != null && sp.getUser().getUsername().startsWith(DEMO_USERNAME_PREFIX))
                .collect(Collectors.toList());

        long totalDemoStudents = demoProfiles.size();

        Map<String, Long> studentsByYear = new LinkedHashMap<>();
        studentsByYear.put("FE", 0L);
        studentsByYear.put("SE", 0L);
        studentsByYear.put("TE", 0L);
        studentsByYear.put("BE", 0L);

        Map<Integer, Long> studentsBySem = new LinkedHashMap<>();
        for (int s = 1; s <= 8; s++) studentsBySem.put(s, 0L);

        long duplicateUsernames = 0;
        long duplicateRolls = 0;
        long orphanedRecords = 0;
        long missingSemesters = 0;

        Set<String> seenUsernames = new HashSet<>();
        Set<String> seenRolls = new HashSet<>();

        long totalEnrollments = 0;
        long totalRecords = 0;
        long totalScores = 0;
        long totalAttendance = 0;
        long totalRemedialTasks = 0;

        for (StudentProfile sp : demoProfiles) {
            String u = sp.getUser().getUsername();
            if (!seenUsernames.add(u)) duplicateUsernames++;
            if (!seenRolls.add(sp.getRollNumber())) duplicateRolls++;

            Integer sem = sp.getCurrentSemester();
            String yr = sp.getCurrentYearCode();

            if (sem == null || yr == null) {
                missingSemesters++;
            } else {
                studentsBySem.put(sem, studentsBySem.getOrDefault(sem, 0L) + 1);
                studentsByYear.put(yr, studentsByYear.getOrDefault(yr, 0L) + 1);
            }

            List<SubjectEnrollment> enrollments = subjectEnrollmentRepository.findByStudentProfileId(sp.getId());
            totalEnrollments += enrollments.size();
            for (SubjectEnrollment se : enrollments) {
                if (se.getAttendancePercentage() != null) totalAttendance++;
                if (se.getSubject() == null) orphanedRecords++;
            }

            List<AcademicRecord> records = academicRecordRepository.findByStudentProfileId(sp.getId());
            totalRecords += records.size();

            List<ExamAssessmentScore> scores = examAssessmentScoreRepository.findByStudentProfileId(sp.getId());
            totalScores += scores.size();

            List<AssignedMicroTask> tasks = assignedMicroTaskRepository.findByStudentProfileId(sp.getId());
            totalRemedialTasks += tasks.stream().filter(t -> "EXAM_REMEDIAL".equalsIgnoreCase(t.getCategory())).count();
        }

        return DemoSeedResultDto.builder()
                .success(totalDemoStudents == 200 && duplicateUsernames == 0 && missingSemesters == 0)
                .message("Verification completed for demo student population.")
                .isDryRun(false)
                .totalDemoStudents(totalDemoStudents)
                .studentsPerAcademicYear(studentsByYear)
                .studentsPerSemester(studentsBySem)
                .subjectEnrollmentsCount(totalEnrollments)
                .academicRecordsCount(totalRecords)
                .examMarksCount(totalScores)
                .attendanceRecordsCount(totalAttendance)
                .remedialAssignmentsCount(totalRemedialTasks)
                .duplicateUsernamesCount(duplicateUsernames)
                .duplicateRollNumbersCount(duplicateRolls)
                .orphanedRecordsCount(orphanedRecords)
                .missingSemestersCount(missingSemesters)
                .build();
    }

    private double calculateProficiency(int idx, int seed) {
        if (idx <= 5) {
            // Top 20%: 82% to 94%
            return 0.82 + (seed % 13) * 0.01;
        } else if (idx <= 18) {
            // Middle 52%: 68% to 81%
            return 0.68 + (seed % 14) * 0.01;
        } else if (idx <= 23) {
            // Borderline / Remedial 20%: 52% to 67%
            return 0.52 + (seed % 16) * 0.01;
        } else {
            // Backlog risk 8%: 38% to 50%
            return 0.38 + (seed % 13) * 0.01;
        }
    }

    private double calculateAttendance(double proficiency, int seed, Long subjectId) {
        double delta = ((seed + subjectId) % 11 - 5) * 1.5;
        double base = proficiency * 100.0;
        return Math.min(96.0, Math.max(62.0, Math.round((base + delta) * 10.0) / 10.0));
    }

    private String getYearCode(int sem) {
        if (sem <= 2) return "FE";
        if (sem <= 4) return "SE";
        if (sem <= 6) return "TE";
        return "BE";
    }

    private int getAdmissionYear(int sem) {
        if (sem <= 2) return 2025;
        if (sem <= 4) return 2024;
        if (sem <= 6) return 2023;
        return 2022;
    }

    private String calculateLetterGrade(double pct) {
        if (pct >= 85.0) return "O";
        if (pct >= 75.0) return "A+";
        if (pct >= 65.0) return "A";
        if (pct >= 55.0) return "B+";
        if (pct >= 50.0) return "B";
        if (pct >= 40.0) return "C";
        return "F";
    }

    private double calculateGradePoint(double pct) {
        if (pct >= 85.0) return 10.0;
        if (pct >= 75.0) return 9.0;
        if (pct >= 65.0) return 8.0;
        if (pct >= 55.0) return 7.0;
        if (pct >= 50.0) return 6.0;
        if (pct >= 40.0) return 5.0;
        return 0.0;
    }
}

