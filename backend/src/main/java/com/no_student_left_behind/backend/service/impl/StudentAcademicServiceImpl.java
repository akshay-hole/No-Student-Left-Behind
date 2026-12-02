package com.no_student_left_behind.backend.service.impl;



import com.no_student_left_behind.backend.dto.*;

import com.no_student_left_behind.backend.entity.*;

import com.no_student_left_behind.backend.repository.*;

import com.no_student_left_behind.backend.service.StudentAcademicService;

import lombok.RequiredArgsConstructor;

import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;



import java.math.BigDecimal;

import java.math.RoundingMode;

import java.time.LocalDate;

import java.util.*;

import java.util.stream.Collectors;



@Service

@RequiredArgsConstructor

@Slf4j

public class StudentAcademicServiceImpl implements StudentAcademicService {



    private final StudentProfileRepository studentProfileRepository;

    private final AcademicRecordRepository academicRecordRepository;

    private final SubjectEnrollmentRepository subjectEnrollmentRepository;

    private final ExamAssessmentScoreRepository examAssessmentScoreRepository;

    private final SubjectRepository subjectRepository;

    private final SemesterRepository semesterRepository;

    private final AssessmentSchemeRepository assessmentSchemeRepository;

    private final AssessmentComponentRepository assessmentComponentRepository;

    private final FacultySubjectAssignmentRepository facultySubjectAssignmentRepository;



    private static final BigDecimal ATTENDANCE_BENCHMARK = BigDecimal.valueOf(75.00);

    private static final BigDecimal REMEDIATION_BENCHMARK = BigDecimal.valueOf(70.00);

    private static final BigDecimal PASSING_BENCHMARK = BigDecimal.valueOf(50.00);



    @Override

    @Transactional(readOnly = true)

    public StudentLongitudinalHistoryDto getLongitudinalHistory(String username, Long studentProfileId) {

        StudentProfile student = resolveStudent(username, studentProfileId);

        List<Semester> allSemesters = semesterRepository.findAll().stream()

                .sorted(Comparator.comparing(Semester::getSemesterNumber))

                .toList();



        List<SemesterAcademicRecordDto> semesterRecords = new ArrayList<>();

        BigDecimal cumulativeEarnedPoints = BigDecimal.ZERO;

        BigDecimal cumulativeEvaluatedCredits = BigDecimal.ZERO;

        int totalDegreeCredits = 0;

        int completedDegreeCredits = 0;

        double sumAttendance = 0.0;

        int attendanceCount = 0;



        int admissionYear = student.getAdmissionYear() != null ? student.getAdmissionYear() : 2023;

        EvaluationContext ctx = createEvaluationContext(student);



        for (Semester sem : allSemesters) {

            int semNum = sem.getSemesterNumber();

            String yearCode = sem.getAcademicYear() != null ? sem.getAcademicYear().getCode() : getYearCodeForSemester(semNum);

            String yearName = sem.getAcademicYear() != null ? sem.getAcademicYear().getName() : getYearNameForSemester(semNum);

            

            // Academic session calculation e.g. FE -> 2023-2024, SE -> 2024-2025

            int academicYearOffset = (semNum - 1) / 2;

            int startYear = admissionYear + academicYearOffset;

            String sessionStr = startYear + " - " + (startYear + 1);



            // Process enrolled courses and evaluate grades for this semester

            SemesterEvaluationResult evalResult = evaluateSemester(student, sem, ctx);



            // Update cumulative totals across evaluated semesters

            if (evalResult.getSemesterCredits() > 0 && evalResult.getEvaluatedCredits().compareTo(BigDecimal.ZERO) > 0) {

                cumulativeEarnedPoints = cumulativeEarnedPoints.add(evalResult.getEarnedGradePoints());

                cumulativeEvaluatedCredits = cumulativeEvaluatedCredits.add(evalResult.getEvaluatedCredits());

            }

            totalDegreeCredits += evalResult.getSemesterCredits();

            completedDegreeCredits += evalResult.getClearedCredits();



            if (evalResult.getAverageAttendance() != null) {

                sumAttendance += evalResult.getAverageAttendance();

                attendanceCount++;

            }



            BigDecimal currentCgpa = cumulativeEvaluatedCredits.compareTo(BigDecimal.ZERO) > 0

                    ? cumulativeEarnedPoints.divide(cumulativeEvaluatedCredits, 2, RoundingMode.HALF_UP)

                    : null;



            // Generate verified milestone events for longitudinal memory

            List<String> events = new ArrayList<>();

            if ("CLEARED".equals(evalResult.getStatus())) {

                events.add("Sem " + semNum + ": " + (evalResult.getSgpa() != null ? String.format("%.2f", evalResult.getSgpa()) + " SGPA" : "Cleared") + " · All Courses Cleared");

            } else if ("ATKT".equals(evalResult.getStatus())) {

                events.add("Sem " + semNum + ": ATKT Backlog Flagged · Immediate Remediation Required");

            } else if ("IN_PROGRESS".equals(evalResult.getStatus())) {

                events.add("Sem " + semNum + ": Active Evaluation Term · Ongoing CIE Assessments");

            } else {

                events.add("Sem " + semNum + ": Scheduled Future Term");

            }



            if (evalResult.getAverageAttendance() != null) {

                if (evalResult.getAverageAttendance() < 75.0) {

                    events.add(String.format("Attendance Alert: %.1f%% (< 75%%)", evalResult.getAverageAttendance()));

                } else {

                    events.add(String.format("Attendance Benchmark Met: %.1f%%", evalResult.getAverageAttendance()));

                }

            }



            SemesterAcademicRecordDto semDto = SemesterAcademicRecordDto.builder()

                    .semesterNumber(semNum)

                    .yearCode(yearCode)

                    .academicYearName(yearName)

                    .academicSession(sessionStr)

                    .termType(sem.getTermType())

                    .status(evalResult.getStatus())

                    .sgpa(evalResult.getSgpa())

                    .cumulativeCgpa(currentCgpa != null ? currentCgpa.doubleValue() : null)

                    .attendancePercentage(evalResult.getAverageAttendance())

                    .hasAttendanceDeficit(evalResult.getAverageAttendance() != null && evalResult.getAverageAttendance() < 75.0)

                    .totalCredits(evalResult.getSemesterCredits())

                    .earnedCredits(evalResult.getClearedCredits())

                    .coursesCount(evalResult.getCourses().size())

                    .clearedCoursesCount(evalResult.getClearedCoursesCount())

                    .remarks(evalResult.getRemarks())

                    .events(events)

                    .courses(evalResult.getCourses())

                    .build();



            semesterRecords.add(semDto);

        }



        // Compute 4-Year Longitudinal Trend Summaries (FE, SE, TE, BE)

        List<YearSummaryDto> yearSummaries = buildYearSummaries(student, semesterRecords, admissionYear);



        Double finalCgpa = cumulativeEvaluatedCredits.compareTo(BigDecimal.ZERO) > 0

                ? cumulativeEarnedPoints.divide(cumulativeEvaluatedCredits, 2, RoundingMode.HALF_UP).doubleValue()

                : student.getCurrentCgpa();



        long activeGapsCount = semesterRecords.stream()

                .flatMap(s -> s.getCourses().stream())

                .filter(c -> Boolean.TRUE.equals(c.getRemedialDrillRequired()))

                .count();



        String standing = activeGapsCount >= 2 ? "Critical At-Risk" : (activeGapsCount == 1 ? "Attention Needed" : "Good Standing");

        Double overallAttendance = attendanceCount > 0 ? Math.round((sumAttendance / attendanceCount) * 10.0) / 10.0 : null;



        return StudentLongitudinalHistoryDto.builder()

                .studentProfileId(student.getId())

                .rollNumber(student.getRollNumber())

                .studentName(student.getUser() != null ? (student.getUser().getFirstName() + " " + student.getUser().getLastName()) : student.getRollNumber())

                .branch(student.getBranch())

                .admissionYear(admissionYear)

                .graduationYearExpected(student.getGraduationYearExpected())

                .currentYearCode(student.getCurrentYearCode())

                .currentSemester(student.getCurrentSemester())

                .currentCgpa(finalCgpa)

                .totalAdvisoryPoints(student.getTotalAdvisoryPoints())

                .academicStanding(standing)

                .totalDegreeCredits(totalDegreeCredits)

                .completedDegreeCredits(completedDegreeCredits)

                .overallAttendancePercentage(overallAttendance)

                .semesters(semesterRecords)

                .years(yearSummaries)

                .build();

    }



    @Override

    @Transactional(readOnly = true)

    public StudentTranscriptDto getTranscript(String username, Long studentProfileId, Integer semesterNumber) {

        StudentProfile student = resolveStudent(username, studentProfileId);

        int targetSem = (semesterNumber != null && semesterNumber >= 1 && semesterNumber <= 8)

                ? semesterNumber

                : (student.getCurrentSemester() != null ? student.getCurrentSemester() : 1);



        Semester sem = semesterRepository.findBySemesterNumber(targetSem)

                .orElseGet(() -> semesterRepository.findAll().stream()

                        .filter(s -> Objects.equals(s.getSemesterNumber(), targetSem))

                        .findFirst()

                        .orElse(null));



        List<StudentCourseMarksDto> courses;

        if (sem != null) {

            EvaluationContext ctx = createEvaluationContext(student);

            SemesterEvaluationResult eval = evaluateSemester(student, sem, ctx);

            courses = eval.getCourses();

        } else {

            courses = Collections.emptyList();

        }



        long activeGaps = courses.stream()

                .filter(c -> Boolean.TRUE.equals(c.getRemedialDrillRequired()))

                .count();

        String standing = activeGaps >= 2 ? "Critical At-Risk" : (activeGaps == 1 ? "Attention Needed" : "Good Standing");



        return StudentTranscriptDto.builder()

                .studentProfileId(student.getId())

                .rollNumber(student.getRollNumber())

                .studentName(student.getUser() != null ? (student.getUser().getFirstName() + " " + student.getUser().getLastName()) : student.getRollNumber())

                .branch(student.getBranch())

                .currentYearCode(student.getCurrentYearCode())

                .currentSemester(targetSem)

                .currentCgpa(student.getCurrentCgpa())

                .totalAdvisoryPoints(student.getTotalAdvisoryPoints())

                .academicStanding(standing)

                .courses(courses)

                .build();

    }



    @Override

    @Transactional(readOnly = true)

    public SemesterAcademicRecordDto getSemesterRecord(String username, Long studentProfileId, Integer semesterNumber) {

        StudentLongitudinalHistoryDto history = getLongitudinalHistory(username, studentProfileId);

        return history.getSemesters().stream()

                .filter(s -> Objects.equals(s.getSemesterNumber(), semesterNumber))

                .findFirst()

                .orElseThrow(() -> new IllegalArgumentException("Semester record not found for semester: " + semesterNumber));

    }



    @Override

    @Transactional

    public void updateSubjectAttendance(Long studentProfileId, Long subjectId, Double attendancePercentage) {

        if (attendancePercentage == null || attendancePercentage < 0.0 || attendancePercentage > 100.0) {

            throw new IllegalArgumentException("Attendance percentage must be between 0.00 and 100.00.");

        }



        SubjectEnrollment enrollment = subjectEnrollmentRepository

                .findByStudentProfileIdAndSubjectId(studentProfileId, subjectId)

                .orElseGet(() -> {

                    StudentProfile sp = studentProfileRepository.findById(studentProfileId)

                            .orElseThrow(() -> new IllegalArgumentException("Student profile not found: " + studentProfileId));

                    Subject sub = subjectRepository.findById(subjectId)

                            .orElseThrow(() -> new IllegalArgumentException("Subject not found: " + subjectId));

                    return subjectEnrollmentRepository.save(SubjectEnrollment.builder()

                            .studentProfile(sp)

                            .subject(sub)

                            .attendancePercentage(attendancePercentage)

                            .build());

                });



        enrollment.setAttendancePercentage(attendancePercentage);

        subjectEnrollmentRepository.save(enrollment);



        // Cascade update to semester AcademicRecord

        if (enrollment.getSubject() != null && enrollment.getSubject().getSemester() != null) {

            Semester sem = enrollment.getSubject().getSemester();

            List<SubjectEnrollment> semesterEnrollments = subjectEnrollmentRepository

                    .findByStudentProfileIdAndSemesterNumberWithSubject(studentProfileId, sem.getSemesterNumber());



            double avg = semesterEnrollments.stream()

                    .filter(se -> se.getAttendancePercentage() != null)

                    .mapToDouble(SubjectEnrollment::getAttendancePercentage)

                    .average()

                    .orElse(attendancePercentage);



            academicRecordRepository.findByStudentProfileIdAndSemesterId(studentProfileId, sem.getId())

                    .ifPresent(record -> {

                        record.setAttendancePercentage(Math.round(avg * 10.0) / 10.0);

                        academicRecordRepository.save(record);

                    });

        }

    }



    // ==========================================

    // Internal Evaluation & Calculation Engine

    // ==========================================



    private SemesterEvaluationResult evaluateSemester(StudentProfile student, Semester sem, EvaluationContext ctx) {

        int semNum = sem.getSemesterNumber();

        int currentSem = student.getCurrentSemester() != null ? student.getCurrentSemester() : 1;



        // 1. Resolve enrolled subjects for this student in this semester

        List<SubjectEnrollment> enrollments = (ctx != null && ctx.enrollmentsBySemester != null)

                ? ctx.enrollmentsBySemester.getOrDefault(semNum, Collections.emptyList())

                : subjectEnrollmentRepository.findByStudentProfileIdAndSemesterNumberWithSubject(student.getId(), semNum);



        // If no explicit enrollments exist, automatically discover department curriculum subjects

        if (enrollments.isEmpty()) {

            List<Subject> deptSubjects = (ctx != null && ctx.deptSubjectsBySemester != null)

                    ? ctx.deptSubjectsBySemester.getOrDefault(semNum, Collections.emptyList())

                    : subjectRepository.findByDepartmentAndSemesterSemesterNumber(student.getBranch(), semNum);

            if (deptSubjects.isEmpty()) {

                deptSubjects = subjectRepository.findBySemesterNumberWithSemesterAndYear(semNum).stream()

                        .filter(s -> s.getDepartment() == null || s.getDepartment().equalsIgnoreCase(student.getBranch()))

                        .toList();

            }



            enrollments = new ArrayList<>();

            for (Subject s : deptSubjects) {

                // In-memory evaluation placeholder: no synthetic database insertion, no fabricated attendance

                SubjectEnrollment se = SubjectEnrollment.builder()

                        .studentProfile(student)

                        .subject(s)

                        .attendancePercentage(null)

                        .build();

                enrollments.add(se);

            }

        }



        List<StudentCourseMarksDto> evaluatedCourses = new ArrayList<>();

        BigDecimal totalEarnedGradePoints = BigDecimal.ZERO;

        BigDecimal totalEvaluatedCredits = BigDecimal.ZERO;

        int semesterTotalCredits = 0;

        int clearedCredits = 0;

        int clearedCourses = 0;

        boolean hasAnyBacklog = false;

        boolean hasAnyPending = false;

        double sumAttendance = 0.0;

        int attendanceCount = 0;



        for (SubjectEnrollment se : enrollments) {

            Subject subject = se.getSubject();

            int credits = (subject.getCredits() != null && subject.getCredits() > 0) ? subject.getCredits() : 4;

            semesterTotalCredits += credits;



            Double subjectAttendance = se.getAttendancePercentage();

            if (subjectAttendance != null) {

                sumAttendance += subjectAttendance;

                attendanceCount++;

            }



            // Fast in-memory Instructor lookup from EvaluationContext

            String instructor = "Course Faculty Advisor";

            FacultySubjectAssignment assignment = ctx != null ? ctx.assignmentBySubjectId.get(subject.getId()) : null;

            if (assignment != null && assignment.getFacultyProfile() != null && assignment.getFacultyProfile().getUser() != null) {

                instructor = assignment.getFacultyProfile().getUser().getFirstName() + " " + assignment.getFacultyProfile().getUser().getLastName();

            }



            // Real exam assessment scores query from EvaluationContext

            List<ExamAssessmentScore> scores = ctx != null 

                    ? ctx.scoresBySubjectId.getOrDefault(subject.getId(), Collections.emptyList())

                    : examAssessmentScoreRepository.findByStudentProfileIdAndSubjectId(student.getId(), subject.getId());



            // Check dynamic assessment scheme from EvaluationContext

            AssessmentScheme scheme = ctx != null

                    ? ctx.schemeBySubjectId.get(subject.getId())

                    : assessmentSchemeRepository.findFirstBySubjectIdAndStatus(subject.getId(), "PUBLISHED").orElse(null);



            CourseEvaluation courseEval = evaluateCourse(subject, scores, scheme, subjectAttendance, instructor, credits, semNum, ctx);

            evaluatedCourses.add(courseEval.getCourseMarksDto());



            // Track academic standing and GPA contributions

            if ("CLEARED".equalsIgnoreCase(courseEval.getStanding()) || "Cleared CIE".equalsIgnoreCase(courseEval.getStanding())) {

                clearedCourses++;

                clearedCredits += credits;

            } else if ("Backlog Risk".equalsIgnoreCase(courseEval.getStanding()) || "AB".equalsIgnoreCase(courseEval.getGrade()) || "F".equalsIgnoreCase(courseEval.getGrade())) {

                hasAnyBacklog = true;

            }



            if ("PENDING".equalsIgnoreCase(courseEval.getAssessmentStatus())) {

                hasAnyPending = true;

            }



            if (courseEval.getGradePoint() != null) {

                BigDecimal creditBd = BigDecimal.valueOf(credits);

                BigDecimal pointsForCourse = BigDecimal.valueOf(courseEval.getGradePoint()).multiply(creditBd);

                totalEarnedGradePoints = totalEarnedGradePoints.add(pointsForCourse);

                totalEvaluatedCredits = totalEvaluatedCredits.add(creditBd);

            }

        }



        // Calculate SGPA with BigDecimal

        Double sgpa = null;

        if (totalEvaluatedCredits.compareTo(BigDecimal.ZERO) > 0) {

            sgpa = totalEarnedGradePoints.divide(totalEvaluatedCredits, 2, RoundingMode.HALF_UP).doubleValue();

        }



        Double avgAttendance = attendanceCount > 0 ? Math.round((sumAttendance / attendanceCount) * 10.0) / 10.0 : null;



        String semesterStatus;

        if (semNum > currentSem) {

            semesterStatus = "UPCOMING";

        } else if (hasAnyBacklog) {

            semesterStatus = "ATKT";

        } else if (hasAnyPending && semNum == currentSem) {

            semesterStatus = "IN_PROGRESS";

        } else {

            semesterStatus = "CLEARED";

        }



        String remarks = "CLEARED".equals(semesterStatus)

                ? "Academic term cleared successfully with good standing."

                : ("ATKT".equals(semesterStatus)

                ? "Term backlogs identified. Remedial examination required."

                : ("IN_PROGRESS".equals(semesterStatus)

                ? "Active academic term. Continuous internal evaluations in progress."

                : "Scheduled future academic term."));



        return SemesterEvaluationResult.builder()

                .semester(sem)

                .status(semesterStatus)

                .sgpa(sgpa)

                .earnedGradePoints(totalEarnedGradePoints)

                .evaluatedCredits(totalEvaluatedCredits)

                .semesterCredits(semesterTotalCredits)

                .clearedCredits(clearedCredits)

                .clearedCoursesCount(clearedCourses)

                .averageAttendance(avgAttendance)

                .remarks(remarks)

                .courses(evaluatedCourses)

                .build();

    }



    private CourseEvaluation evaluateCourse(

            Subject subject,

            List<ExamAssessmentScore> scores,

            AssessmentScheme scheme,

            Double attendance,

            String instructor,

            int credits,

            int semesterNumber,

            EvaluationContext ctx

    ) {

        List<AssessmentComponentScoreDto> componentScores = new ArrayList<>();

        Map<String, ExamAssessmentScore> scoreMap = scores.stream()

                .collect(Collectors.toMap(

                        s -> s.getExamType().toUpperCase(),

                        s -> s,

                        (existing, replacement) -> replacement

                ));



        BigDecimal totalObtainedBd = BigDecimal.ZERO;

        BigDecimal totalMaxBd = BigDecimal.ZERO;

        boolean hasAnyRecorded = false;

        boolean isAllAbsent = !scores.isEmpty();

        boolean isAllExempt = !scores.isEmpty();

        boolean hasPending = false;



        // Legacy values for compatibility

        Double ut1 = null, ut1Max = 30.0;

        Double inSem = null, inSemMax = 30.0;

        Double ut2 = null, ut2Max = 30.0;

        Double tw = null, twMax = 25.0;

        Double prelim = null, prelimMax = 70.0;



        if (scheme != null && scheme.getComponents() != null && !scheme.getComponents().isEmpty()) {

            List<AssessmentComponent> components = (ctx != null && ctx.componentsBySchemeId.containsKey(scheme.getId()))

                    ? ctx.componentsBySchemeId.get(scheme.getId()).stream()

                            .sorted(Comparator.comparing(c -> c.getSequenceOrder() != null ? c.getSequenceOrder() : 0))

                            .toList()

                    : assessmentComponentRepository.findBySchemeIdOrderBySequenceOrderAsc(scheme.getId());



            for (AssessmentComponent c : components) {

                String code = c.getComponentCode().toUpperCase();

                ExamAssessmentScore score = scoreMap.get(code);



                BigDecimal compMax = c.getMaxRawMarks();

                BigDecimal compObtained = null;

                BigDecimal compPct = null;

                String compStatus = "PENDING";

                Boolean isPassed = null;

                String remarks = null;



                if (score != null) {

                    if (Boolean.TRUE.equals(score.getIsAbsent()) || "ABSENT".equalsIgnoreCase(score.getStatus())) {

                        compStatus = "ABSENT";

                        compObtained = BigDecimal.ZERO;

                        compPct = BigDecimal.ZERO;

                        isPassed = false;

                        remarks = "Absent for Examination";

                        isAllExempt = false;

                    } else if (Boolean.TRUE.equals(score.getIsExempt()) || "EXEMPT".equalsIgnoreCase(score.getStatus())) {

                        compStatus = "EXEMPT";

                        remarks = "Exempted";

                        isAllAbsent = false;

                    } else if ("PENDING".equalsIgnoreCase(score.getStatus()) || score.getObtainedMarks() == null) {

                        compStatus = "PENDING";

                        hasPending = true;

                        isAllAbsent = false;

                        isAllExempt = false;

                    } else {

                        compStatus = "RECORDED";

                        hasAnyRecorded = true;

                        isAllAbsent = false;

                        isAllExempt = false;

                        double obt = Math.min(score.getObtainedMarks(), compMax.doubleValue());

                        compObtained = BigDecimal.valueOf(obt).setScale(2, RoundingMode.HALF_UP);

                        compPct = compObtained.divide(compMax, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).setScale(1, RoundingMode.HALF_UP);

                        isPassed = c.getPassingMarks() != null && compObtained.compareTo(c.getPassingMarks()) >= 0;

                        remarks = score.getRemarks();



                        totalObtainedBd = totalObtainedBd.add(compObtained);

                        totalMaxBd = totalMaxBd.add(compMax);

                    }

                } else {

                    hasPending = true;

                    isAllAbsent = false;

                    isAllExempt = false;

                }



                // Map legacy variables

                if ("UNIT_TEST_1".equals(code)) {

                    ut1 = compObtained != null ? compObtained.doubleValue() : null;

                    ut1Max = compMax.doubleValue();

                } else if ("IN_SEM".equals(code)) {

                    inSem = compObtained != null ? compObtained.doubleValue() : null;

                    inSemMax = compMax.doubleValue();

                } else if ("UNIT_TEST_2".equals(code)) {

                    ut2 = compObtained != null ? compObtained.doubleValue() : null;

                    ut2Max = compMax.doubleValue();

                } else if ("TERM_WORK".equals(code)) {

                    tw = compObtained != null ? compObtained.doubleValue() : null;

                    twMax = compMax.doubleValue();

                } else if ("PRELIM".equals(code)) {

                    prelim = compObtained != null ? compObtained.doubleValue() : null;

                    prelimMax = compMax.doubleValue();

                }



                componentScores.add(AssessmentComponentScoreDto.builder()

                        .componentCode(c.getComponentCode())

                        .displayName(c.getDisplayName())

                        .category(c.getCategory())

                        .maxMarks(compMax)

                        .obtainedMarks(compObtained)

                        .percentage(compPct)

                        .weightagePercent(c.getWeightagePercent())

                        .status(compStatus)

                        .isMandatory(c.getIsMandatory())

                        .passingMarks(c.getPassingMarks())

                        .isPassed(isPassed)

                        .remarks(remarks)

                        .build());

            }

        } else {

            // Default Standard CIE Components

            String[][] defaultComponents = {

                    {"UNIT_TEST_1", "Unit Test 1", "30.0"},

                    {"IN_SEM", "In-Semester Examination", "30.0"},

                    {"UNIT_TEST_2", "Unit Test 2", "30.0"},

                    {"TERM_WORK", "Term Work & Continuous Evaluation", "25.0"},

                    {"PRELIM", "Preliminary Examination", "70.0"}

            };



            for (String[] def : defaultComponents) {

                String code = def[0];

                BigDecimal compMax = new BigDecimal(def[2]);

                ExamAssessmentScore score = scoreMap.get(code);



                BigDecimal compObtained = null;

                BigDecimal compPct = null;

                String compStatus = "PENDING";

                Boolean isPassed = null;

                String remarks = null;



                if (score != null) {

                    if (Boolean.TRUE.equals(score.getIsAbsent()) || "ABSENT".equalsIgnoreCase(score.getStatus())) {

                        compStatus = "ABSENT";

                        compObtained = BigDecimal.ZERO;

                        compPct = BigDecimal.ZERO;

                        isPassed = false;

                        remarks = "Absent";

                        isAllExempt = false;

                    } else if (Boolean.TRUE.equals(score.getIsExempt()) || "EXEMPT".equalsIgnoreCase(score.getStatus())) {

                        compStatus = "EXEMPT";

                        remarks = "Exempted";

                        isAllAbsent = false;

                    } else if ("PENDING".equalsIgnoreCase(score.getStatus()) || score.getObtainedMarks() == null) {

                        compStatus = "PENDING";

                        hasPending = true;

                        isAllAbsent = false;

                        isAllExempt = false;

                    } else {

                        compStatus = "RECORDED";

                        hasAnyRecorded = true;

                        isAllAbsent = false;

                        isAllExempt = false;

                        double obt = Math.min(score.getObtainedMarks(), compMax.doubleValue());

                        compObtained = BigDecimal.valueOf(obt).setScale(2, RoundingMode.HALF_UP);

                        compPct = compObtained.divide(compMax, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).setScale(1, RoundingMode.HALF_UP);

                        isPassed = compPct.compareTo(BigDecimal.valueOf(40.0)) >= 0;

                        remarks = score.getRemarks();



                        totalObtainedBd = totalObtainedBd.add(compObtained);

                        totalMaxBd = totalMaxBd.add(compMax);

                    }

                } else {

                    hasPending = true;

                    isAllAbsent = false;

                    isAllExempt = false;

                }



                if ("UNIT_TEST_1".equals(code)) {

                    ut1 = compObtained != null ? compObtained.doubleValue() : null;

                    ut1Max = compMax.doubleValue();

                } else if ("IN_SEM".equals(code)) {

                    inSem = compObtained != null ? compObtained.doubleValue() : null;

                    inSemMax = compMax.doubleValue();

                } else if ("UNIT_TEST_2".equals(code)) {

                    ut2 = compObtained != null ? compObtained.doubleValue() : null;

                    ut2Max = compMax.doubleValue();

                } else if ("TERM_WORK".equals(code)) {

                    tw = compObtained != null ? compObtained.doubleValue() : null;

                    twMax = compMax.doubleValue();

                } else if ("PRELIM".equals(code)) {

                    prelim = compObtained != null ? compObtained.doubleValue() : null;

                    prelimMax = compMax.doubleValue();

                }



                componentScores.add(AssessmentComponentScoreDto.builder()

                        .componentCode(code)

                        .displayName(def[1])

                        .category("THEORY_INTERNAL")

                        .maxMarks(compMax)

                        .obtainedMarks(compObtained)

                        .percentage(compPct)

                        .weightagePercent(BigDecimal.valueOf(20.0))

                        .status(compStatus)

                        .isMandatory(true)

                        .passingMarks(compMax.multiply(BigDecimal.valueOf(0.40)))

                        .isPassed(isPassed)

                        .remarks(remarks)

                        .build());

            }

        }



        // Determine Overall Course Status, Percentage, Grade & Grade Point

        String courseStatus;

        Double totalObt = null;

        Double totalMx = null;

        Double overallPct = null;

        String grade = "PENDING";

        Double gradePoint = null;

        String standing = "Pending Evaluation";

        boolean isRemedialRequired = false;



        if (isAllAbsent) {

            courseStatus = "ABSENT";

            grade = "AB";

            gradePoint = 0.0;

            standing = "Absent - Reassessment Required";

            totalObt = 0.0;

            totalMx = totalMaxBd.doubleValue();

            overallPct = 0.0;

            isRemedialRequired = true;

        } else if (isAllExempt) {

            courseStatus = "EXEMPT";

            grade = "EX";

            gradePoint = null;

            standing = "Exempted";

        } else if (hasAnyRecorded && totalMaxBd.compareTo(BigDecimal.ZERO) > 0) {

            courseStatus = "RECORDED";

            totalObt = totalObtainedBd.setScale(1, RoundingMode.HALF_UP).doubleValue();

            totalMx = totalMaxBd.setScale(1, RoundingMode.HALF_UP).doubleValue();

            BigDecimal pctBd = totalObtainedBd.divide(totalMaxBd, 4, RoundingMode.HALF_UP)

                    .multiply(BigDecimal.valueOf(100))

                    .setScale(1, RoundingMode.HALF_UP);

            overallPct = pctBd.doubleValue();



            // Institutional letter grade assignment

            if (pctBd.compareTo(BigDecimal.valueOf(85.0)) >= 0) {

                grade = "O";

                gradePoint = 10.0;

            } else if (pctBd.compareTo(BigDecimal.valueOf(75.0)) >= 0) {

                grade = "A+";

                gradePoint = 9.0;

            } else if (pctBd.compareTo(BigDecimal.valueOf(65.0)) >= 0) {

                grade = "A";

                gradePoint = 8.0;

            } else if (pctBd.compareTo(BigDecimal.valueOf(55.0)) >= 0) {

                grade = "B+";

                gradePoint = 7.0;

            } else if (pctBd.compareTo(BigDecimal.valueOf(50.0)) >= 0) {

                grade = "B";

                gradePoint = 6.0;

            } else if (pctBd.compareTo(BigDecimal.valueOf(40.0)) >= 0) {

                grade = "C";

                gradePoint = 5.0;

            } else {

                grade = "F";

                gradePoint = 0.0;

            }



            standing = pctBd.compareTo(PASSING_BENCHMARK) >= 0 ? "Cleared CIE" : "Backlog Risk";

            // Authoritative subject-level remediation rule: < 70% threshold

            isRemedialRequired = pctBd.compareTo(REMEDIATION_BENCHMARK) < 0;

        } else {

            courseStatus = "PENDING";

            grade = "PENDING";

            standing = "Pending Evaluation";

        }



        StudentCourseMarksDto marksDto = StudentCourseMarksDto.builder()

                .subjectId(subject.getId())

                .subjectCode(subject.getCode())

                .subjectName(subject.getName())

                .semesterNumber(semesterNumber)

                .yearCode(getYearCodeForSemester(semesterNumber))

                .instructorName(instructor)

                .credits(credits)

                .gradePoint(gradePoint)

                .unitTest1(ut1)

                .unitTest1Max(ut1 != null ? ut1Max : null)

                .inSem(inSem)

                .inSemMax(inSem != null ? inSemMax : null)

                .unitTest2(ut2)

                .unitTest2Max(ut2 != null ? ut2Max : null)

                .termWork(tw)

                .termWorkMax(tw != null ? twMax : null)

                .prelim(prelim)

                .prelimMax(prelim != null ? prelimMax : null)

                .totalObtained(totalObt)

                .totalMax(totalMx)

                .overallPercentage(overallPct)

                .grade(grade)

                .standing(standing)

                .assessmentStatus(courseStatus)

                .attendancePercentage(attendance)

                .hasAttendanceDeficit(attendance != null && attendance < 75.0)

                .weakTopicId(null)

                .weakTopicName(isRemedialRequired ? subject.getName() + " (< 70% Benchmark)" : null)

                .remedialDrillRequired(isRemedialRequired)

                .calculationMethod(scheme != null ? scheme.getCalculationMethod() : "RAW_SUM")

                .components(componentScores)

                .build();



        return CourseEvaluation.builder()

                .courseMarksDto(marksDto)

                .grade(grade)

                .gradePoint(gradePoint)

                .standing(standing)

                .assessmentStatus(courseStatus)

                .totalScore(totalObt)

                .build();

    }



    private void saveOrPreserveAcademicRecord(StudentProfile student, Semester sem, SemesterEvaluationResult eval, BigDecimal currentCgpa) {

        Optional<AcademicRecord> opt = academicRecordRepository.findByStudentProfileIdAndSemesterId(student.getId(), sem.getId());

        AcademicRecord record = opt.orElseGet(() -> AcademicRecord.builder()

                .studentProfile(student)

                .semester(sem)

                .build());



        // Do not silently overwrite a locked historical cleared record if no new marks were evaluated

        if ("CLEARED".equals(record.getStatus()) && eval.getSgpa() == null) {

            return;

        }



        boolean changed = record.getId() == null;

        if (eval.getSgpa() != null && !Objects.equals(record.getTermSgpa(), eval.getSgpa())) {

            record.setTermSgpa(eval.getSgpa());

            changed = true;

        }

        if (currentCgpa != null && !Objects.equals(record.getCumulativeCgpa(), currentCgpa.doubleValue())) {

            record.setCumulativeCgpa(currentCgpa.doubleValue());

            changed = true;

        }

        if (eval.getAverageAttendance() != null && !Objects.equals(record.getAttendancePercentage(), eval.getAverageAttendance())) {

            record.setAttendancePercentage(eval.getAverageAttendance());

            changed = true;

        }

        if (!Objects.equals(record.getStatus(), eval.getStatus())) {

            record.setStatus(eval.getStatus());

            changed = true;

        }

        if (!Objects.equals(record.getRemarks(), eval.getRemarks())) {

            record.setRemarks(eval.getRemarks());

            changed = true;

        }



        if (changed) {

            academicRecordRepository.save(record);

        }

    }



    private List<YearSummaryDto> buildYearSummaries(StudentProfile student, List<SemesterAcademicRecordDto> semesters, int admissionYear) {

        List<YearSummaryDto> summaries = new ArrayList<>();

        String[] yearCodes = {"FE", "SE", "TE", "BE"};

        String[] yearTitles = {"First Year (FE)", "Second Year (SE)", "Third Year (TE)", "Final Year (BE)"};

        int currentSem = student.getCurrentSemester() != null ? student.getCurrentSemester() : 1;



        for (int i = 0; i < 4; i++) {

            String yCode = yearCodes[i];

            String yTitle = yearTitles[i];

            int semA = (i * 2) + 1;

            int semB = (i * 2) + 2;

            int startYear = admissionYear + i;

            String period = startYear + " - " + (startYear + 1);



            SemesterAcademicRecordDto s1 = semesters.stream().filter(s -> s.getSemesterNumber() == semA).findFirst().orElse(null);

            SemesterAcademicRecordDto s2 = semesters.stream().filter(s -> s.getSemesterNumber() == semB).findFirst().orElse(null);



            String status;

            String sgpaText = "Upcoming";

            String notes;

            List<String> events = new ArrayList<>();



            if (currentSem > semB) {

                status = "Completed";

                Double aSgpa = s1 != null ? s1.getSgpa() : null;

                Double bSgpa = s2 != null ? s2.getSgpa() : null;

                if (aSgpa != null && bSgpa != null) {

                    double avg = Math.round(((aSgpa + bSgpa) / 2.0) * 100.0) / 100.0;

                    sgpaText = String.format("%.2f", avg);

                } else if (aSgpa != null) {

                    sgpaText = String.format("%.2f", aSgpa);

                } else {

                    sgpaText = "Completed";

                }

                notes = "All academic requirements and continuous evaluations successfully verified.";

                if (s1 != null && s1.getSgpa() != null) events.add(String.format("Sem %d: %.2f SGPA", semA, s1.getSgpa()));

                if (s2 != null && s2.getSgpa() != null) events.add(String.format("Sem %d: %.2f SGPA", semB, s2.getSgpa()));

                events.add("Academic Year Requirements Satisfied");

            } else if (currentSem >= semA) {

                status = "In Progress (Active Term)";

                Double activeSgpa = (s1 != null && s1.getSgpa() != null) ? s1.getSgpa() : (s2 != null ? s2.getSgpa() : null);

                sgpaText = activeSgpa != null ? String.format("%.2f", activeSgpa) : "In Progress";

                notes = "Current enrolled academic term. Ongoing assessment scores and subject-level remedial loops active.";

                if (s1 != null) events.add("Sem " + semA + " (" + s1.getStatus() + ")");

                if (s2 != null) events.add("Sem " + semB + " (" + s2.getStatus() + ")");

                events.add("Advisory Performance Points Tracking Active");

            } else {

                status = "Scheduled";

                sgpaText = "Upcoming";

                notes = "Scheduled curriculum term. Preserves longitudinal placement and elective prerequisites.";

                events.add("Sem " + semA + ": Scheduled");

                events.add("Sem " + semB + ": Scheduled");

            }



            summaries.add(YearSummaryDto.builder()

                    .yearCode(yCode)

                    .yearTitle(yTitle)

                    .period(period)

                    .sgpa(sgpaText)

                    .status(status)

                    .notes(notes)

                    .events(events)

                    .semesterNumbers(List.of(semA, semB))

                    .build());

        }



        return summaries;

    }



    private StudentProfile resolveStudent(String username, Long studentProfileId) {

        StudentProfile student = null;

        if (studentProfileId != null) {

            student = studentProfileRepository.findById(studentProfileId).orElse(null);

        } else if (username != null) {

            student = studentProfileRepository.findByUserUsername(username).orElse(null);

        }

        if (student == null) {

            throw new IllegalArgumentException("Student profile not found.");

        }

        return student;

    }



    private String getYearCodeForSemester(int sem) {

        if (sem <= 2) return "FE";

        if (sem <= 4) return "SE";

        if (sem <= 6) return "TE";

        return "BE";

    }



    private String getYearNameForSemester(int sem) {

        if (sem <= 2) return "First Year";

        if (sem <= 4) return "Second Year";

        if (sem <= 6) return "Third Year";

        return "Final Year";

    }



    private static class EvaluationContext {

        final Map<Long, List<ExamAssessmentScore>> scoresBySubjectId;

        final Map<Long, AssessmentScheme> schemeBySubjectId;

        final Map<Long, List<AssessmentComponent>> componentsBySchemeId;

        final Map<Long, FacultySubjectAssignment> assignmentBySubjectId;

        final Map<Integer, List<SubjectEnrollment>> enrollmentsBySemester;

        final Map<Integer, List<Subject>> deptSubjectsBySemester;



        EvaluationContext(

                List<ExamAssessmentScore> allScores,

                List<AssessmentScheme> allSchemes,

                List<AssessmentComponent> allComponents,

                List<FacultySubjectAssignment> allAssignments,

                List<SubjectEnrollment> allEnrollments,

                List<Subject> allDeptSubjects

        ) {

            this.scoresBySubjectId = allScores.stream()

                    .filter(s -> s.getSubject() != null)

                    .collect(Collectors.groupingBy(s -> s.getSubject().getId()));



            this.schemeBySubjectId = allSchemes.stream()

                    .filter(s -> s.getSubject() != null && "PUBLISHED".equalsIgnoreCase(s.getStatus()))

                    .collect(Collectors.toMap(s -> s.getSubject().getId(), s -> s, (a, b) -> a));



            this.componentsBySchemeId = allComponents.stream()

                    .filter(c -> c.getScheme() != null)

                    .collect(Collectors.groupingBy(c -> c.getScheme().getId()));



            this.assignmentBySubjectId = allAssignments.stream()

                    .filter(a -> a.getSubject() != null)

                    .collect(Collectors.toMap(a -> a.getSubject().getId(), a -> a, (a, b) -> a));



            this.enrollmentsBySemester = allEnrollments.stream()

                    .filter(se -> se.getSubject() != null && se.getSubject().getSemester() != null && se.getSubject().getSemester().getSemesterNumber() != null)

                    .collect(Collectors.groupingBy(se -> se.getSubject().getSemester().getSemesterNumber()));



            this.deptSubjectsBySemester = allDeptSubjects.stream()

                    .filter(s -> s.getSemester() != null && s.getSemester().getSemesterNumber() != null)

                    .collect(Collectors.groupingBy(s -> s.getSemester().getSemesterNumber()));

        }

    }



    private EvaluationContext createEvaluationContext(StudentProfile student) {

        return new EvaluationContext(

                examAssessmentScoreRepository.findByStudentProfileId(student.getId()),

                assessmentSchemeRepository.findAll(),

                assessmentComponentRepository.findAll(),

                facultySubjectAssignmentRepository.findAll(),

                subjectEnrollmentRepository.findByStudentProfileIdWithSubjectAndSemester(student.getId()),

                student.getBranch() != null ? subjectRepository.findByDepartmentWithSemesterAndYear(student.getBranch()) : Collections.emptyList()

        );

    }



    // Value Objects for Evaluation Pipeline

    @lombok.Value

    @lombok.Builder

    private static class SemesterEvaluationResult {

        Semester semester;

        String status;

        Double sgpa;

        BigDecimal earnedGradePoints;

        BigDecimal evaluatedCredits;

        int semesterCredits;

        int clearedCredits;

        int clearedCoursesCount;

        Double averageAttendance;

        String remarks;

        List<StudentCourseMarksDto> courses;

    }



    @lombok.Value

    @lombok.Builder

    private static class CourseEvaluation {

        StudentCourseMarksDto courseMarksDto;

        String grade;

        Double gradePoint;

        String standing;

        String assessmentStatus;

        Double totalScore;

    }

}



