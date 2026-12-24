package com.no_student_left_behind.backend.security;

import com.no_student_left_behind.backend.config.SecurityConfig;
import com.no_student_left_behind.backend.controller.AccountController;
import com.no_student_left_behind.backend.controller.AdminController;
import com.no_student_left_behind.backend.controller.AttendanceController;
import com.no_student_left_behind.backend.controller.StudentImportController;
import com.no_student_left_behind.backend.controller.AiController;
import com.no_student_left_behind.backend.controller.DepartmentController;
import com.no_student_left_behind.backend.controller.FacultyController;
import com.no_student_left_behind.backend.controller.OpportunityCatalogController;
import com.no_student_left_behind.backend.controller.QuestionBankController;
import com.no_student_left_behind.backend.controller.RecommendationController;
import com.no_student_left_behind.backend.entity.FacultyProfile;
import com.no_student_left_behind.backend.entity.StudentProfile;
import com.no_student_left_behind.backend.repository.DepartmentRepository;
import com.no_student_left_behind.backend.repository.FacultyProfileRepository;
import com.no_student_left_behind.backend.repository.FacultySubjectAssignmentRepository;
import com.no_student_left_behind.backend.repository.MentorshipNoteRepository;
import com.no_student_left_behind.backend.repository.StudentProfileRepository;
import com.no_student_left_behind.backend.repository.SubjectRepository;
import com.no_student_left_behind.backend.repository.UserRepository;
import com.no_student_left_behind.backend.service.AccountService;
import com.no_student_left_behind.backend.service.AdminService;
import com.no_student_left_behind.backend.service.AttendanceService;
import com.no_student_left_behind.backend.service.StudentImportService;
import com.no_student_left_behind.backend.service.AiService;
import com.no_student_left_behind.backend.service.AuditLogService;
import com.no_student_left_behind.backend.service.CatalogScopeService;
import com.no_student_left_behind.backend.service.DataInitializerService;
import com.no_student_left_behind.backend.service.DemoDataSeederService;
import com.no_student_left_behind.backend.service.DepartmentScopeService;
import com.no_student_left_behind.backend.service.DepartmentService;
import com.no_student_left_behind.backend.service.FacultyAssignmentService;
import com.no_student_left_behind.backend.service.FacultyInsightsService;
import com.no_student_left_behind.backend.service.FacultyService;
import com.no_student_left_behind.backend.service.OpportunityCatalogService;
import com.no_student_left_behind.backend.service.OpportunityStudentService;
import com.no_student_left_behind.backend.service.QuestionBankService;
import com.no_student_left_behind.backend.service.RecommendationService;
import com.no_student_left_behind.backend.service.TeachingAllocationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web-layer access rules: URL matchers in SecurityConfig, @PreAuthorize on controllers, and the
 * real StudentSecurityService for BOLA checks. All services/repositories are mocks, so this test
 * never connects to a database or an AI provider.
 */
@WebMvcTest(controllers = {AiController.class, AdminController.class, DepartmentController.class, FacultyController.class,
        QuestionBankController.class, OpportunityCatalogController.class, RecommendationController.class,
        AttendanceController.class, StudentImportController.class, AccountController.class})
@Import({SecurityConfig.class, JwtAuthenticationEntryPoint.class, StudentSecurityService.class, CatalogScopeService.class})
class SecurityRulesWebTest {

    @Autowired private MockMvc mvc;

    // security infrastructure
    @MockBean private CustomUserDetailsService customUserDetailsService;
    @MockBean private JwtTokenProvider jwtTokenProvider;

    // controller + StudentSecurityService collaborators
    @MockBean private AiService aiService;
    @MockBean private TeachingAllocationService teachingAllocationService;
    @MockBean private AdminService adminService;
    @MockBean private DepartmentService departmentService;
    @MockBean private AuditLogService auditLogService;
    @MockBean private DataInitializerService dataInitializerService;
    @MockBean private DemoDataSeederService demoDataSeederService;
    @MockBean private DepartmentScopeService departmentScopeService;
    @MockBean private FacultyService facultyService;
    @MockBean private FacultyInsightsService facultyInsightsService;
    @MockBean private FacultyAssignmentService facultyAssignmentService;
    @MockBean private FacultyProfileRepository facultyProfileRepository;
    @MockBean private FacultySubjectAssignmentRepository facultySubjectAssignmentRepository;
    @MockBean private MentorshipNoteRepository mentorshipNoteRepository;
    @MockBean private StudentProfileRepository studentProfileRepository;
    @MockBean private UserRepository userRepository;
    @MockBean private QuestionBankService questionBankService;
    @MockBean private OpportunityCatalogService opportunityCatalogService;
    @MockBean private OpportunityStudentService opportunityStudentService;
    @MockBean private RecommendationService recommendationService;
    @MockBean private AttendanceService attendanceService;
    @MockBean private StudentImportService studentImportService;
    @MockBean private AccountService accountService;
    @MockBean private DepartmentRepository departmentRepository;
    @MockBean private SubjectRepository subjectRepository;

    private final StudentProfile alice = StudentProfile.builder().id(1L).branch("Computer Engineering").build();
    private final StudentProfile bob = StudentProfile.builder().id(2L).branch("Mechanical Engineering").build();

    @BeforeEach
    void data() {
        when(studentProfileRepository.findById(1L)).thenReturn(Optional.of(alice));
        when(studentProfileRepository.findById(2L)).thenReturn(Optional.of(bob));
        when(studentProfileRepository.findByUserUsername("alice")).thenReturn(Optional.of(alice));
        FacultyProfile cs = new FacultyProfile();
        cs.setDepartment("Computer Engineering");
        when(facultyProfileRepository.findByUserUsername("prof")).thenReturn(Optional.of(cs));
        when(mentorshipNoteRepository.findByStudentProfileIdOrderByCreatedAtDesc(anyLong())).thenReturn(List.of());
    }

    private void expect(MockHttpServletRequestBuilder req, String role, int status) throws Exception {
        String name = switch (role) {
            case "STUDENT" -> "alice";
            case "FACULTY" -> "prof";
            case "DEPT_ADMIN" -> "cs-hod";
            default -> "root";
        };
        mvc.perform(req.with(user(name).roles(role))).andExpect(status().is(status));
    }

    // ------------------------------------------------------------ authentication

    @Test
    void anonymousCallersGet401() throws Exception {
        mvc.perform(get("/api/v1/faculty/insights")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/ai/study-guide")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/admin/users")).andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------ role boundaries

    @Test
    void studentsCannotReachFacultyOrAdminApis() throws Exception {
        expect(get("/api/v1/faculty/insights"), "STUDENT", 403);
        expect(get("/api/v1/faculty/cohort"), "STUDENT", 403);
        expect(get("/api/v1/admin/users"), "STUDENT", 403);
        expect(delete("/api/v1/departments/1"), "STUDENT", 403);
    }

    @Test
    void facultyCannotReachAdminApis() throws Exception {
        expect(get("/api/v1/faculty/insights"), "FACULTY", 200);
        expect(get("/api/v1/admin/users"), "FACULTY", 403);
        expect(post("/api/v1/admin/reset-and-seed"), "FACULTY", 403);
    }

    @Test
    void onlyAdminsAllocateSubjectsToFaculty() throws Exception {
        String body = "{\"facultyUsername\":\"prof\",\"subjectId\":5,\"division\":\"Div A\",\"academicYear\":\"AY 2025-2026\"}";
        expect(post("/api/v1/faculty/assign-subject").contentType("application/json").content(body), "STUDENT", 403);
        expect(post("/api/v1/faculty/assign-subject").contentType("application/json").content(body), "FACULTY", 403);
        verify(teachingAllocationService, never()).assignSubject(any(), any());
        expect(post("/api/v1/faculty/assign-subject").contentType("application/json").content(body), "DEPT_ADMIN", 200);
        expect(post("/api/v1/faculty/assign-subject").contentType("application/json").content(body), "ADMIN", 200);
    }

    @Test
    void deptAdminCannotUseSuperAdminOnlyEndpoints() throws Exception {
        expect(get("/api/v1/admin/users"), "DEPT_ADMIN", 200);
        expect(post("/api/v1/admin/reset-and-seed"), "DEPT_ADMIN", 403);
        expect(get("/api/v1/admin/demo-seeder/preview"), "DEPT_ADMIN", 403);
        expect(get("/api/v1/admin/department-admins"), "DEPT_ADMIN", 403);
        expect(delete("/api/v1/departments/1"), "DEPT_ADMIN", 403);
        verify(dataInitializerService, never()).resetAndSeedAllData();
        verify(departmentService, never()).archiveDepartment(anyLong());
    }

    @Test
    void superAdminCanUseSuperAdminEndpoints() throws Exception {
        expect(delete("/api/v1/departments/1"), "ADMIN", 200);
        verify(departmentService).archiveDepartment(1L);
    }

    // ------------------------------------------------------------ AI endpoints

    @Test
    void freeTextAiEndpointsAreStaffOnly() throws Exception {
        expect(get("/api/v1/ai/quiz"), "STUDENT", 403);
        expect(get("/api/v1/ai/diagnose"), "STUDENT", 403);
        expect(get("/api/v1/ai/quiz"), "FACULTY", 200);
        expect(get("/api/v1/ai/study-guide"), "STUDENT", 200);
        verify(aiService, times(1)).generateQuizQuestions(any(), any(), anyInt());
    }

    @Test
    void questionBankIsStaffOnlyBecauseItContainsAnswers() throws Exception {
        expect(get("/api/v1/question-bank/subjects"), "STUDENT", 403);
        expect(get("/api/v1/question-bank/subjects/1"), "STUDENT", 403);
        expect(post("/api/v1/question-bank/questions/1/archive"), "STUDENT", 403);
        expect(get("/api/v1/question-bank/subjects"), "FACULTY", 200);
        expect(get("/api/v1/question-bank/subjects"), "DEPT_ADMIN", 200);
        verify(questionBankService, never()).setActive(any(), anyLong(), anyBoolean());
    }

    @Test
    void opportunityCatalogueAndClaimReviewAreStaffOnly() throws Exception {
        expect(get("/api/v1/opportunities/manage"), "STUDENT", 403);
        expect(get("/api/v1/opportunities/manage/claims"), "STUDENT", 403);
        expect(post("/api/v1/opportunities/manage/claims/1/verify"), "STUDENT", 403);
        expect(get("/api/v1/opportunities/manage"), "FACULTY", 200);
        expect(get("/api/v1/opportunities/manage/claims"), "DEPT_ADMIN", 200);
        verify(opportunityCatalogService, never()).verify(any(), anyLong(), any());
    }

    @Test
    void onlyStudentsRecordTheirOwnOpportunityProgress() throws Exception {
        String body = "{\"action\":\"SAVE\"}";
        expect(post("/api/v1/recommendations/opportunities/7/progress").contentType("application/json").content(body), "FACULTY", 403);
        expect(post("/api/v1/recommendations/opportunities/7/progress").contentType("application/json").content(body), "STUDENT", 200);
        // the profile is always the caller's own, never one named in the request
        verify(opportunityStudentService, times(1)).act(eq(alice), eq(7L), eq("SAVE"), isNull(), isNull());
    }

    @Test
    void attendanceAlertsAndCorrectionReviewAreStaffOnly() throws Exception {
        expect(get("/api/v1/attendance/alerts"), "STUDENT", 403);
        expect(get("/api/v1/attendance/corrections"), "STUDENT", 403);
        expect(post("/api/v1/attendance/corrections/1/approve"), "STUDENT", 403);
        expect(get("/api/v1/attendance/alerts"), "FACULTY", 200);
        expect(get("/api/v1/attendance/corrections"), "DEPT_ADMIN", 200);
        verify(attendanceService, never()).approveCorrection(any(), anyLong(), any());
    }

    @Test
    void onlyStudentsRequestCorrectionsAndOnlyForThemselves() throws Exception {
        String body = "{\"recordId\":5,\"reason\":\"I was present in class\"}";
        expect(post("/api/v1/attendance/me/corrections").contentType("application/json").content(body), "FACULTY", 403);
        expect(post("/api/v1/attendance/me/corrections").contentType("application/json").content(body), "STUDENT", 200);
        verify(attendanceService, times(1)).requestCorrection(eq(alice), eq(5L), eq("I was present in class"));
    }

    @Test
    void studentImportIsForAdministratorsOnly() throws Exception {
        String body = "{\"csv\":\"x\",\"dryRun\":true}";
        expect(post("/api/v1/admin/students/import").contentType("application/json").content(body), "STUDENT", 403);
        expect(post("/api/v1/admin/students/import").contentType("application/json").content(body), "FACULTY", 403);
        expect(post("/api/v1/admin/students/import").contentType("application/json").content(body), "DEPT_ADMIN", 200);
        verify(studentImportService, times(1)).importCsv(any(), eq("x"), eq(true));
    }

    @Test
    void changingAPasswordRequiresSigningIn() throws Exception {
        String body = "{\"currentPassword\":\"old\",\"newPassword\":\"New12345\"}";
        mvc.perform(post("/api/v1/account/password").contentType("application/json").content(body)).andExpect(status().isUnauthorized());
        expect(post("/api/v1/account/password").contentType("application/json").content(body), "STUDENT", 200);
        verify(accountService, times(1)).changePassword("alice", "old", "New12345");
    }

    // ------------------------------------------------------------ BOLA

    @Test
    void studentCannotFetchAnotherStudentsCareerGuidance() throws Exception {
        expect(get("/api/v1/ai/career-guidance").param("studentProfileId", "2"), "STUDENT", 403);
        verify(aiService, never()).generateCareerRecommendation(any(), anyBoolean());
    }

    @Test
    void facultyCannotReadNotesOfStudentOutsideTheirDepartment() throws Exception {
        expect(get("/api/v1/faculty/students/1/notes"), "FACULTY", 200);
        expect(get("/api/v1/faculty/students/2/notes"), "FACULTY", 403);
        verify(mentorshipNoteRepository, never()).findByStudentProfileIdOrderByCreatedAtDesc(2L);
    }

    @Test
    void deptAdminCannotReadNotesOfStudentOutsideTheirDepartment() throws Exception {
        when(departmentScopeService.isUserAuthorizedForDepartmentName("cs-hod", "Computer Engineering")).thenReturn(true);
        expect(get("/api/v1/faculty/students/1/notes"), "DEPT_ADMIN", 200);
        expect(get("/api/v1/faculty/students/2/notes"), "DEPT_ADMIN", 403);
    }
}
