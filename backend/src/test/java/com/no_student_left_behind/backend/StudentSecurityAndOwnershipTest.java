package com.no_student_left_behind.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.no_student_left_behind.backend.dto.TaskStatusUpdateRequest;
import com.no_student_left_behind.backend.entity.AssignedMicroTask;
import com.no_student_left_behind.backend.entity.StudentProfile;
import com.no_student_left_behind.backend.repository.AssignedMicroTaskRepository;
import com.no_student_left_behind.backend.repository.StudentProfileRepository;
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

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class StudentSecurityAndOwnershipTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private StudentProfileRepository studentProfileRepository;

    @Autowired
    private AssignedMicroTaskRepository assignedMicroTaskRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private StudentProfile student1;
    private StudentProfile student2;
    private String student1Token;
    private String student2Token;

    @BeforeEach
    void setUp() {
        List<StudentProfile> students = studentProfileRepository.findAllWithUser();
        assertTrue(students.size() >= 2, "Database must have at least 2 student profiles for ownership tests.");
        student1 = students.get(0);
        student2 = students.get(1);

        student1Token = jwtTokenProvider.generateTokenFromUsername(student1.getUser().getUsername());
        student2Token = jwtTokenProvider.generateTokenFromUsername(student2.getUser().getUsername());
    }

    // ==========================================
    // 1. Student Accessing Their Own Record (200 OK)
    // ==========================================

    @Test
    @DisplayName("Student accessing own profile returns 200 OK with correct roll number")
    void testStudentAccessOwnProfile() throws Exception {
        mockMvc.perform(get("/api/v1/students/profile")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(student1.getId().intValue())))
                .andExpect(jsonPath("$.rollNumber", is(student1.getRollNumber())))
                .andExpect(jsonPath("$.username", is(student1.getUser().getUsername())));
    }

    @Test
    @DisplayName("Student accessing own transcript returns 200 OK without specifying studentProfileId")
    void testStudentAccessOwnTranscript() throws Exception {
        mockMvc.perform(get("/api/v1/students/transcript")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentProfileId", is(student1.getId().intValue())))
                .andExpect(jsonPath("$.rollNumber", is(student1.getRollNumber())));
    }

    @Test
    @DisplayName("Student accessing own dashboard returns 200 OK")
    void testStudentAccessOwnDashboard() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/summary")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rollNumber", is(student1.getRollNumber())));
    }

    @Test
    @DisplayName("Student accessing own exam assessments returns 200 OK")
    void testStudentAccessOwnExamAssessments() throws Exception {
        mockMvc.perform(get("/api/v1/students/exam-assessments")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk());
    }

    // ==========================================
    // 2. Student Accessing Another Student's Record (403 Forbidden - BOLA/IDOR)
    // ==========================================

    @Test
    @DisplayName("Student accessing another student's transcript by ID receives 403 Forbidden")
    void testStudentAccessOtherStudentTranscriptForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/students/transcript")
                        .param("studentProfileId", student2.getId().toString())
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error", is("Forbidden")));
    }

    @Test
    @DisplayName("Student accessing another student's dashboard by ID receives 403 Forbidden")
    void testStudentAccessOtherStudentDashboardForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/summary")
                        .param("studentProfileId", student2.getId().toString())
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error", is("Forbidden")));
    }

    @Test
    @DisplayName("Student accessing another student's exam assessments by ID receives 403 Forbidden")
    void testStudentAccessOtherStudentExamAssessmentsForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/students/exam-assessments")
                        .param("studentProfileId", student2.getId().toString())
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error", is("Forbidden")));
    }

    @Test
    @DisplayName("Student accessing another student's career guidance by ID receives 403 Forbidden")
    void testStudentAccessOtherStudentCareerGuidanceForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/ai/career-guidance")
                        .param("studentProfileId", student2.getId().toString())
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error", is("Forbidden")));
    }

    @Test
    @DisplayName("Student updating another student's task status receives 403 Forbidden")
    void testStudentUpdateOtherStudentTaskForbidden() throws Exception {
        // Create a task belonging to student2
        AssignedMicroTask task = AssignedMicroTask.builder()
                .studentProfile(student2)
                .title("Student 2 Private Task")
                .description("Task for student 2")
                .priority("HIGH")
                .pointsReward(50)
                .dueDate(LocalDate.now().plusDays(2))
                .status("PENDING")
                .build();
        task = assignedMicroTaskRepository.save(task);

        TaskStatusUpdateRequest updateRequest = TaskStatusUpdateRequest.builder()
                .status("COMPLETED")
                .build();

        // Student 1 attempts to update student 2's task
        mockMvc.perform(patch("/api/v1/tasks/" + task.getId() + "/status")
                        .header("Authorization", "Bearer " + student1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error", is("Forbidden")));
    }

    // ==========================================
    // 3. Unauthenticated Requests (401 Unauthorized)
    // ==========================================

    @Test
    @DisplayName("Unauthenticated request to transcript receives 401 Unauthorized")
    void testUnauthenticatedTranscriptRequest() throws Exception {
        mockMvc.perform(get("/api/v1/students/transcript"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", is("Unauthorized")));
    }

    @Test
    @DisplayName("Unauthenticated request to profile receives 401 Unauthorized")
    void testUnauthenticatedProfileRequest() throws Exception {
        mockMvc.perform(get("/api/v1/students/profile"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", is("Unauthorized")));
    }

    @Test
    @DisplayName("Unauthenticated request to dashboard receives 401 Unauthorized")
    void testUnauthenticatedDashboardRequest() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/summary"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", is("Unauthorized")));
    }

    @Test
    @DisplayName("Unauthenticated request to tasks receives 401 Unauthorized")
    void testUnauthenticatedTasksRequest() throws Exception {
        mockMvc.perform(get("/api/v1/tasks"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", is("Unauthorized")));
    }

    // ==========================================
    // 4. Expired or Invalid JWT (401 Unauthorized)
    // ==========================================

    @Test
    @DisplayName("Request with invalid JWT receives 401 Unauthorized")
    void testInvalidJwtRequest() throws Exception {
        mockMvc.perform(get("/api/v1/students/transcript")
                        .header("Authorization", "Bearer invalid.jwt.token.value"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", is("Unauthorized")));
    }

    // ==========================================
    // 5. Unauthorized Role Access (403 Forbidden)
    // ==========================================

    @Test
    @DisplayName("Student accessing admin user list receives 403 Forbidden")
    void testStudentAccessAdminUsersForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error", is("Forbidden")));
    }

    @Test
    @DisplayName("Student accessing faculty list receives 403 Forbidden")
    void testStudentAccessFacultyForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/faculty")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error", is("Forbidden")));
    }

    // ==========================================
    // 6. Student Attempting to Modify Official Academic Data (403 Forbidden)
    // ==========================================

    @Test
    @DisplayName("Student attempting to record official exam marks receives 403 Forbidden")
    void testStudentModifyOfficialMarksForbidden() throws Exception {
        String fakeMarksPayload = """
            {
              "subjectId": 1,
              "topicId": 1,
              "examType": "UNIT_TEST_1",
              "academicYear": "AY 2025-2026",
              "maxMarks": 25.0,
              "entries": [
                {
                  "studentProfileId": %d,
                  "obtainedMarks": 25.0
                }
              ]
            }
            """.formatted(student1.getId());

        mockMvc.perform(post("/api/v1/faculty/marks")
                        .header("Authorization", "Bearer " + student1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fakeMarksPayload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error", is("Forbidden")));
    }

    @Test
    @DisplayName("Student attempting to create a subject receives 403 Forbidden")
    void testStudentCreateSubjectForbidden() throws Exception {
        String fakeSubjectPayload = """
            {
              "name": "Unauthorized Course",
              "code": "HACK101",
              "department": "Computer Science & Engineering",
              "credits": 4,
              "semesterNumber": 5
            }
            """;

        mockMvc.perform(post("/api/v1/subjects")
                        .header("Authorization", "Bearer " + student1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fakeSubjectPayload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error", is("Forbidden")));
    }

    // ==========================================
    // 7. Answer Key Security Check (No Leaks)
    // ==========================================

    @Test
    @DisplayName("Remedial questions endpoint strips correctIndex and explanation")
    void testRemedialQuestionsDoNotExposeAnswers() throws Exception {
        mockMvc.perform(get("/api/v1/assessments/remedial-questions")
                        .param("topicTitle", "Virtual Memory & Paging")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", not(empty())))
                .andExpect(jsonPath("$[0].question", notNullValue()))
                .andExpect(jsonPath("$[0].options", notNullValue()))
                .andExpect(jsonPath("$[0].correctIndex").doesNotExist())
                .andExpect(jsonPath("$[0].correctOption").doesNotExist())
                .andExpect(jsonPath("$[0].explanation").doesNotExist());
    }
}
