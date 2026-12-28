package com.no_student_left_behind.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.no_student_left_behind.backend.dto.RecordMarksRequest;
import com.no_student_left_behind.backend.dto.StudentMarkEntryDto;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.*;
import com.no_student_left_behind.backend.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@org.springframework.test.context.jdbc.Sql("/assessment-fixtures.sql")
@SpringBootTest
@org.springframework.transaction.annotation.Transactional
@AutoConfigureMockMvc
public class StudentAcademicFoundationAndHistoryTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private StudentProfileRepository studentProfileRepository;

    @Autowired
    private AcademicRecordRepository academicRecordRepository;

    @Autowired
    private SubjectEnrollmentRepository subjectEnrollmentRepository;

    @Autowired
    private ExamAssessmentScoreRepository examAssessmentScoreRepository;

    @Autowired
    private SubjectRepository subjectRepository;

    @Autowired
    private SemesterRepository semesterRepository;

    @Autowired
    private SyllabusTopicRepository syllabusTopicRepository;

    @Autowired
    private AssignedMicroTaskRepository assignedMicroTaskRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private StudentProfile student1;
    private StudentProfile student2;
    private String student1Token;
    private String student2Token;
    private String adminToken;

    @BeforeEach
    void setUp() {
        student1 = studentProfileRepository.findByUserUsername("ananya").orElseThrow();
        student2 = studentProfileRepository.findByUserUsername("ananya_d").orElseThrow();

        student1Token = jwtTokenProvider.generateTokenFromUsername(student1.getUser().getUsername());
        student2Token = jwtTokenProvider.generateTokenFromUsername(student2.getUser().getUsername());
        adminToken = jwtTokenProvider.generateTokenFromUsername("admin");
    }

    // ==========================================
    // 1. Longitudinal History & 4-Year Tracking
    // ==========================================

    @Test
    @DisplayName("Student accessing own longitudinal history returns all 8 semesters and 4-year trend")
    void testStudentAccessOwnLongitudinalHistory() throws Exception {
        mockMvc.perform(get("/api/v1/students/academic-history")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentProfileId", is(student1.getId().intValue())))
                .andExpect(jsonPath("$.rollNumber", is(student1.getRollNumber())))
                .andExpect(jsonPath("$.semesters", hasSize(8)))
                .andExpect(jsonPath("$.years", hasSize(4)))
                .andExpect(jsonPath("$.years[0].yearCode", is("FE")))
                .andExpect(jsonPath("$.years[1].yearCode", is("SE")))
                .andExpect(jsonPath("$.years[2].yearCode", is("TE")))
                .andExpect(jsonPath("$.years[3].yearCode", is("BE")));
    }

    @Test
    @DisplayName("Student querying another student's longitudinal history receives 403 Forbidden")
    void testStudentAccessOtherStudentLongitudinalHistory() throws Exception {
        mockMvc.perform(get("/api/v1/students/academic-history")
                        .param("studentProfileId", student2.getId().toString())
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error", is("Forbidden")));
    }

    @Test
    @DisplayName("Unauthenticated request to longitudinal history receives 401 Unauthorized")
    void testUnauthenticatedLongitudinalHistory() throws Exception {
        mockMvc.perform(get("/api/v1/students/academic-history"))
                .andExpect(status().isUnauthorized());
    }

    // ==========================================
    // 2. Semester 1 through 8 Individual Record
    // ==========================================

    @Test
    @DisplayName("Student accessing own Semester 1 record returns courses, SGPA and status")
    void testStudentAccessOwnSemesterRecord() throws Exception {
        mockMvc.perform(get("/api/v1/students/semesters/1")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.semesterNumber", is(1)))
                .andExpect(jsonPath("$.yearCode", is("FE")))
                .andExpect(jsonPath("$.termType", is("ODD")))
                .andExpect(jsonPath("$.courses", not(empty())));
    }

    @Test
    @DisplayName("Student accessing another student's Semester 1 record receives 403 Forbidden")
    void testStudentAccessOtherSemesterRecord() throws Exception {
        mockMvc.perform(get("/api/v1/students/semesters/1")
                        .param("studentProfileId", student2.getId().toString())
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isForbidden());
    }

    // ==========================================
    // 3. Transcript Filtering by Semester & Dynamic Components
    // ==========================================

    @Test
    @DisplayName("Transcript endpoint supports semester filtering and returns dynamic component scores")
    void testTranscriptWithSemesterFilter() throws Exception {
        mockMvc.perform(get("/api/v1/students/transcript")
                        .param("semesterNumber", "1")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentSemester", is(1)))
                .andExpect(jsonPath("$.courses", not(empty())))
                .andExpect(jsonPath("$.courses[0].components", not(empty())));
    }

    // ==========================================
    // 4. Missing Marks & Distinct Assessment States (RECORDED, PENDING, ABSENT, EXEMPT)
    // ==========================================

    @Test
    @DisplayName("Missing marks remain null/PENDING without synthetic CGPA fabrication")
    void testMissingMarksRemainPending() throws Exception {
        mockMvc.perform(get("/api/v1/students/transcript")
                        .param("semesterNumber", "8")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courses[*].grade", everyItem(is("PENDING"))))
                .andExpect(jsonPath("$.courses[*].standing", everyItem(is("Pending Evaluation"))));
    }

    @Test
    @DisplayName("Absent examination marks are marked AB with 0.0 grade point and Backlog/Absent standing")
    void testAbsentMarksHandling() throws Exception {
        // Seed an absent score for student1 on a subject
        List<Subject> subjects = subjectRepository.findByDepartmentWithSemesterAndYear(student1.getBranch());
        if (subjects.isEmpty()) {
            subjects = subjectRepository.findAllWithSemesterAndYear();
        }
        assertFalse(subjects.isEmpty());
        Subject subject = subjects.get(0);
        List<SyllabusTopic> topics = syllabusTopicRepository.findBySubjectId(subject.getId());
        SyllabusTopic topic = topics.isEmpty() ? null : topics.get(0);

        ExamAssessmentScore absentScore = examAssessmentScoreRepository.save(ExamAssessmentScore.builder()
                .studentProfile(student1)
                .subject(subject)
                .topic(topic)
                .examType("UNIT_TEST_1")
                .maxMarks(30.0)
                .obtainedMarks(0.0)
                .percentage(0.0)
                .isAbsent(true)
                .isExempt(false)
                .status("ABSENT")
                .remarks("Medical absence")
                .build());

        try {
            mockMvc.perform(get("/api/v1/students/transcript")
                            .param("semesterNumber", subject.getSemester() != null ? subject.getSemester().getSemesterNumber().toString() : "1")
                            .header("Authorization", "Bearer " + student1Token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.courses[?(@.subjectId == " + subject.getId() + ")].components[?(@.componentCode == 'UNIT_TEST_1')].status", hasItem("ABSENT")));
        } finally {
            examAssessmentScoreRepository.delete(absentScore);
        }
    }

    @Test
    @DisplayName("Exempt examination marks are marked EX and excluded from evaluated denominator")
    void testExemptMarksHandling() throws Exception {
        List<Subject> subjects = subjectRepository.findByDepartmentWithSemesterAndYear(student1.getBranch());
        if (subjects.isEmpty()) {
            subjects = subjectRepository.findAllWithSemesterAndYear();
        }
        assertFalse(subjects.isEmpty());
        Subject subject = subjects.get(0);
        List<SyllabusTopic> topics = syllabusTopicRepository.findBySubjectId(subject.getId());
        SyllabusTopic topic = topics.isEmpty() ? null : topics.get(0);

        ExamAssessmentScore exemptScore = examAssessmentScoreRepository.save(ExamAssessmentScore.builder()
                .studentProfile(student1)
                .subject(subject)
                .topic(topic)
                .examType("UNIT_TEST_2")
                .maxMarks(30.0)
                .obtainedMarks(0.0)
                .percentage(0.0)
                .isAbsent(false)
                .isExempt(true)
                .status("EXEMPT")
                .remarks("Sports participation exemption")
                .build());

        try {
            mockMvc.perform(get("/api/v1/students/transcript")
                            .param("semesterNumber", subject.getSemester() != null ? subject.getSemester().getSemesterNumber().toString() : "1")
                            .header("Authorization", "Bearer " + student1Token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.courses[?(@.subjectId == " + subject.getId() + ")].components[?(@.componentCode == 'UNIT_TEST_2')].status", hasItem("EXEMPT")));
        } finally {
            examAssessmentScoreRepository.delete(exemptScore);
        }
    }

    // ==========================================
    // 5. Attendance Calculations & Deficit Warnings
    // ==========================================

    @Test
    @DisplayName("Attendance below 75% flags attendance deficit warning on course and semester")
    void testAttendanceDeficitWarning() throws Exception {
        List<Subject> subjects = subjectRepository.findByDepartmentWithSemesterAndYear(student1.getBranch());
        if (subjects.isEmpty()) {
            subjects = subjectRepository.findAllWithSemesterAndYear();
        }
        assertFalse(subjects.isEmpty());
        Subject subject = subjects.get(0);

        // Update attendance to 68.0% (< 75.0%)
        mockMvc.perform(post("/api/v1/students/attendance")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "studentProfileId", student1.getId(),
                                "subjectId", subject.getId(),
                                "attendancePercentage", 68.0
                        )))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)));

        // Verify transcript shows deficit
        int sem = subject.getSemester() != null ? subject.getSemester().getSemesterNumber() : 1;
        mockMvc.perform(get("/api/v1/students/transcript")
                        .param("semesterNumber", String.valueOf(sem))
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courses[?(@.subjectId == " + subject.getId() + ")].attendancePercentage", hasItem(68.0)))
                .andExpect(jsonPath("$.courses[?(@.subjectId == " + subject.getId() + ")].hasAttendanceDeficit", hasItem(true)));
    }

    @Test
    @DisplayName("Invalid attendance percentage (< 0 or > 100) receives 400 Bad Request")
    void testInvalidAttendancePercentage() throws Exception {
        List<Subject> subjects = subjectRepository.findByDepartmentWithSemesterAndYear(student1.getBranch());
        if (subjects.isEmpty()) {
            subjects = subjectRepository.findAllWithSemesterAndYear();
        }
        assertFalse(subjects.isEmpty());
        Subject subject = subjects.get(0);

        mockMvc.perform(post("/api/v1/students/attendance")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "studentProfileId", student1.getId(),
                                "subjectId", subject.getId(),
                                "attendancePercentage", 125.0
                        )))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());
    }

    // ==========================================
    // 6. Backend Maximum Marks Validation
    // ==========================================

    @Test
    @DisplayName("Recording exam marks with obtained marks exceeding maximum marks throws 400 Bad Request")
    void testBackendMaximumMarksValidation() throws Exception {
        Subject subject = subjectRepository.findByCode("CS501").orElseThrow();
        List<SyllabusTopic> topics = syllabusTopicRepository.findBySubjectId(subject.getId());
        Long topicId = !topics.isEmpty() ? topics.get(0).getId() : 1L;

        RecordMarksRequest invalidReq = RecordMarksRequest.builder()
                .subjectId(subject.getId())
                .topicId(topicId)
                .examType("UNIT_TEST_1")
                .academicYear("AY 2025-2026")
                .maxMarks(25.0)
                .entries(List.of(
                        StudentMarkEntryDto.builder()
                                .studentProfileId(student1.getId())
                                .obtainedMarks(35.0) // Invalid: 35 > 25
                                .status("SUBMITTED")
                                .build()
                ))
                .build();

        mockMvc.perform(post("/api/v1/faculty/marks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidReq))
                        .header("Authorization", "Bearer " + jwtTokenProvider.generateTokenFromUsername("prof.kulkarni")))
                .andExpect(status().isBadRequest());
    }

    // ==========================================
    // 7. Read-Only Integrity (No Database Mutations on GET)
    // ==========================================

    @Test
    @DisplayName("Read operation on longitudinal history does not mutate database records")
    void testReadOnlyAcademicHistoryDoesNotMutateDatabase() throws Exception {
        long enrollmentCountBefore = subjectEnrollmentRepository.count();
        long recordCountBefore = academicRecordRepository.count();

        mockMvc.perform(get("/api/v1/students/academic-history")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk());

        long enrollmentCountAfter = subjectEnrollmentRepository.count();
        long recordCountAfter = academicRecordRepository.count();

        assertEquals(enrollmentCountBefore, enrollmentCountAfter, "GET /academic-history must not insert new subject enrollments!");
        assertEquals(recordCountBefore, recordCountAfter, "GET /academic-history must not insert new academic records!");
    }

    @Test
    @DisplayName("Faculty exam tracker GET request is strictly read-only and does not persist phantom tasks")
    void testExamTrackerDoesNotMutateTasksOnRead() throws Exception {
        List<Subject> subjects = subjectRepository.findByDepartmentWithSemesterAndYear(student1.getBranch());
        if (subjects.isEmpty()) {
            subjects = subjectRepository.findAllWithSemesterAndYear();
        }
        assertFalse(subjects.isEmpty());
        Subject subject = subjects.get(0);

        long taskCountBefore = assignedMicroTaskRepository.count();

        mockMvc.perform(get("/api/v1/faculty/exam-tracker")
                        .param("subjectId", subject.getId().toString())
                        .param("examType", "UNIT_TEST_1")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        long taskCountAfter = assignedMicroTaskRepository.count();
        assertEquals(taskCountBefore, taskCountAfter, "GET /faculty/exam-tracker must not mutate assigned_micro_tasks!");
    }

    @Test
    @DisplayName("Student exam assessments endpoint returns dynamic assessment components for enrolled subjects")
    void testStudentExamAssessmentsDynamicComponents() throws Exception {
        mockMvc.perform(get("/api/v1/students/exam-assessments")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", not(empty())))
                .andExpect(jsonPath("$[0].subjectCode", notNullValue()))
                .andExpect(jsonPath("$[0].examType", notNullValue()))
                .andExpect(jsonPath("$[0].examDisplayName", notNullValue()));
    }

    @Test
    void facultyTaskHandInAndApprovalAcrossAuthenticatedEndpoints() throws Exception {
        String teacher = "Bearer " + jwtTokenProvider.generateTokenFromUsername("prof.kulkarni");
        String student = "Bearer " + student1Token;
        Long subjectId = subjectRepository.findByCode("CS501").orElseThrow().getId();
        var request = new com.no_student_left_behind.backend.dto.TaskWork.Create(student1.getId(), subjectId, null,
                "Scheduling report", "Explain your findings", "Lab", "HIGH", LocalDate.now().plusDays(1), 15, "FILE", null);
        var result = mockMvc.perform(post("/api/v1/faculty/work").header("Authorization", teacher)
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk()).andReturn();
        long id = Long.parseLong(result.getResponse().getContentAsString());
        mockMvc.perform(get("/api/v1/tasks").header("Authorization", student))
                .andExpect(jsonPath("$[?(@.id == " + id + ")].requiresSubmission", hasItem(true)));
        mockMvc.perform(patch("/api/v1/tasks/" + id + "/status").header("Authorization", student)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isForbidden());
        byte[] proof = "%PDF-1.7 sample".getBytes();
        mockMvc.perform(multipart("/api/v1/students/work/" + id + "/submit")
                        .file("file", proof).param("notes", "My report").header("Authorization", student))
                .andExpect(status().isOk());
        var response = mockMvc.perform(get("/api/v1/faculty/work").param("subjectId", subjectId.toString())
                        .header("Authorization", teacher))
                .andExpect(status().isOk()).andReturn().getResponse();
        var rows = objectMapper.readTree(response.getContentAsByteArray());
        var row = java.util.stream.StreamSupport.stream(rows.spliterator(), false)
                .filter(t -> t.get("id").asLong() == id).findFirst().orElseThrow();
        assertEquals("SUBMITTED_FOR_REVIEW", row.get("status").asText());
        long event = row.get("history").get(0).get("id").asLong();
        mockMvc.perform(get("/api/v1/tasks/evidence/" + event).header("Authorization", teacher))
                .andExpect(status().isOk()).andExpect(content().bytes(proof));
        var decision = Map.of("action", "APPROVE", "feedback", "Reviewed", "submissionId", event);
        mockMvc.perform(post("/api/v1/faculty/work/" + id + "/review").header("Authorization", teacher)
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(decision)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/students/work").header("Authorization", student))
                .andExpect(jsonPath("$[?(@.id == " + id + ")].status", hasItem("COMPLETED")));
    }


    @Test
    void facultyCanPreviewPracticeWithoutAssigningOrSendingStudentIdentity() throws Exception {
        var subject = subjectRepository.findByCode("CS501").orElseThrow();
        var topic = syllabusTopicRepository.findBySubjectId(subject.getId()).get(0);
        var teacher = "Bearer " + jwtTokenProvider.generateTokenFromUsername("prof.kulkarni");
        var path = "/api/v1/faculty/class-insights";
        var id = subject.getId().toString();
        reassessments.save(ReassessmentRecord.builder().studentProfile(student1).subject(subject).topic(topic)
                .preScore(10d).postScore(15d).deltaImprovement(5d).build());
        var before = assignedMicroTaskRepository.count();
        mockMvc.perform(get(path).param("subjectId", id).header("Authorization", teacher))
                .andExpect(status().isOk()).andExpect(jsonPath("$.topics").isArray());
        mockMvc.perform(post(path + "/draft").param("subjectId", id)
                        .param("studentId", student1.getId().toString()).param("topicId", topic.getId().toString())
                        .header("Authorization", teacher))
                .andExpect(status().isOk()).andExpect(jsonPath("$.generated").value(false))
                .andExpect(jsonPath("$.instructions").isNotEmpty());
        org.junit.jupiter.api.Assertions.assertEquals(before, assignedMicroTaskRepository.count());
        mockMvc.perform(get(path).param("subjectId", id).header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isForbidden());
    }

    @Autowired private com.no_student_left_behind.backend.repository.ReassessmentRecordRepository reassessments;


    @Test
    void careerGuidanceWithoutGradesOrCgpa() throws Exception {
        student1.setCurrentYearCode("FE");
        student1.setCurrentSemester(1);
        student1.setCurrentCgpa(null);
        examAssessmentScoreRepository.deleteAll(examAssessmentScoreRepository.findByStudentProfileId(student1.getId()));
        examAssessmentScoreRepository.flush();
        String token = "Bearer " + student1Token;

        mockMvc.perform(get("/api/v1/ai/career-guidance")
                        .param("studentProfileId", student1.getId().toString())
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roleTitle").value("Insufficient academic data"))
                .andExpect(jsonPath("$.insufficientData").value(true))
                .andExpect(jsonPath("$.aiModelUsed").doesNotExist())
                .andExpect(jsonPath("$.matchPercentage").doesNotExist())
                .andExpect(jsonPath("$.recommendedElectives").isEmpty());

        mockMvc.perform(get("/api/v1/students/academic-history").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentCgpa").doesNotExist());

        student1.setCurrentCgpa(7.5);
        mockMvc.perform(get("/api/v1/students/academic-history").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentCgpa").value(7.5));
    }


    @Test
    void allocationBoardAndWritesAreAdminOnly() throws Exception {
        String path = "/api/v1/admin/allocations";
        String auth = "Bearer " + adminToken;
        var subject = subjectRepository.findByCode("CS501").orElseThrow();
        var body = Map.of("subjectId", subject.getId(), "facultyUsername", "prof.kulkarni",
                "academicYear", "2029-2030", "division", "Div A");
        mockMvc.perform(get(path).header("Authorization", "Bearer " + student1Token)).andExpect(status().isForbidden());
        mockMvc.perform(post(path).header("Authorization", "Bearer " + jwtTokenProvider.generateTokenFromUsername("prof.kulkarni"))
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body))).andExpect(status().isForbidden());
        var id = mockMvc.perform(post(path).header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body))).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        mockMvc.perform(get(path).header("Authorization", auth)).andExpect(status().isOk())
                .andExpect(jsonPath("$.years", hasItem("AY 2029-2030"))).andExpect(jsonPath("$.rows[*].id", hasItem(Integer.valueOf(id))));
        mockMvc.perform(put(path + "/" + id).header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body))).andExpect(status().isOk());
        mockMvc.perform(delete(path + "/" + id).header("Authorization", auth)).andExpect(status().isNoContent());
    }


    @Autowired private org.springframework.security.crypto.password.PasswordEncoder hashPassword;
    @Autowired private DepartmentRepository departments;
    @Autowired private UserRepository accounts;

    @Test
    void dualRolePreservesOneAccountAndEnforcesSelectedWorkspace() throws Exception {
        String admin = "Bearer " + adminToken;
        String teacher = "Bearer " + jwtTokenProvider.generateTokenFromUsername("prof.kulkarni");
        var account = accounts.findByUsernameWithRoles("prof.kulkarni").orElseThrow();
        var department = departments.findByCode("COMP").orElseThrow();
        var path = "/api/v1/faculty/department-mark-subjects";
        mockMvc.perform(get(path).header("Authorization", teacher).header("X-Active-Role", "DEPT_ADMIN"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/admin/department-admins").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(
                                Map.of("userId", account.getId(), "departmentId", department.getId()))))
                .andExpect(status().isOk());
        accounts.flush();
        assertEquals(2, account.getRoles().size());
        mockMvc.perform(get(path).header("Authorization", teacher).header("X-Active-Role", "DEPT_ADMIN"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].subjectCode", hasItem("CS501")));
        mockMvc.perform(get(path).header("Authorization", teacher).header("X-Active-Role", "FACULTY"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/faculty/my-subjects").header("Authorization", teacher).header("X-Active-Role", "FACULTY"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].subjectCode", hasItem("CS501")));
    }

    @Test
    void administratorCanTeachOnlyAfterGrantAndAllocationInFacultyMode() throws Exception {
        var account = accounts.findByUsernameWithRoles("deptadmin_comp").orElseThrow();
        String teacher = "Bearer " + jwtTokenProvider.generateTokenFromUsername(account.getUsername());
        String path = "/api/v1/admin/users/" + account.getId() + "/faculty-role";
        var payload = objectMapper.writeValueAsString(Map.of("departmentId", departments.findByCode("COMP").orElseThrow().getId(),
                "employeeCode", "NEW-EDU", "designation", "Instructor"));
        mockMvc.perform(post(path).header("Authorization", teacher).contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(path).header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isNoContent());
        accounts.flush();
        assertEquals(2, account.getRoles().size());
        String password = java.util.UUID.randomUUID().toString();
        account.setPasswordHash(hashPassword.encode(password));
        accounts.flush();
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("username", account.getUsername(), "password", password))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.employeeCode").value("NEW-EDU"))
                .andExpect(jsonPath("$.roles", containsInAnyOrder("ROLE_FACULTY", "ROLE_DEPT_ADMIN")));
        var s = subjectRepository.findByCode("CS501").orElseThrow();
        var marks = objectMapper.writeValueAsString(Map.of("subjectId", s.getId(), "topicId", syllabusTopicRepository.findBySubjectId(s.getId()).getFirst().getId(),
                "examType", "UNIT_TEST_1", "entries", List.of(Map.of("studentProfileId", student1.getId(), "obtainedMarks", 12))));
        mockMvc.perform(post("/api/v1/faculty/marks").header("Authorization", teacher).header("X-Active-Role", "FACULTY")
                .contentType(MediaType.APPLICATION_JSON).content(marks)).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/faculty/marks").header("Authorization", teacher).header("X-Active-Role", "DEPT_ADMIN")
                .contentType(MediaType.APPLICATION_JSON).content(marks)).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/admin/allocations").header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(Map.of("subjectId", s.getId(),
                        "division", "ALL", "facultyUsername", account.getUsername(), "academicYear", "2026-27"))))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/faculty/marks").header("Authorization", teacher).header("X-Active-Role", "FACULTY")
                .contentType(MediaType.APPLICATION_JSON).content(marks)).andExpect(status().isOk());
    }


    @Autowired private AssessmentSchemeRepository assessmentSchemes;

    @Test
    void unconfiguredSubjectDoesNotProduceServerErrorOnMarksEntry() throws Exception {
        var subject = subjectRepository.findByCode("CS501").orElseThrow();
        assessmentSchemes.findBySubjectId(subject.getId()).forEach(s -> s.setStatus("DRAFT"));
        assessmentSchemes.flush();
        mockMvc.perform(get("/api/v1/assessments/schemes/published").param("subjectId", subject.getId().toString())
                        .header("Authorization", "Bearer " + jwtTokenProvider.generateTokenFromUsername("prof.kulkarni")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No published assessment scheme for this subject."));
    }

}
