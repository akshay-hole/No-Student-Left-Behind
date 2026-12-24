package com.no_student_left_behind.backend.security;

import com.no_student_left_behind.backend.config.SecurityConfig;
import com.no_student_left_behind.backend.controller.AssessmentSchemeController;
import com.no_student_left_behind.backend.controller.DepartmentController;
import com.no_student_left_behind.backend.controller.SubjectController;
import com.no_student_left_behind.backend.dto.AssessmentSchemeResponse;
import com.no_student_left_behind.backend.dto.DepartmentResponse;
import com.no_student_left_behind.backend.dto.SubjectResponseDto;
import com.no_student_left_behind.backend.entity.Department;
import com.no_student_left_behind.backend.entity.FacultyProfile;
import com.no_student_left_behind.backend.entity.FacultySubjectAssignment;
import com.no_student_left_behind.backend.entity.StudentProfile;
import com.no_student_left_behind.backend.entity.Subject;
import com.no_student_left_behind.backend.repository.DepartmentRepository;
import com.no_student_left_behind.backend.repository.FacultyProfileRepository;
import com.no_student_left_behind.backend.repository.FacultySubjectAssignmentRepository;
import com.no_student_left_behind.backend.repository.StudentProfileRepository;
import com.no_student_left_behind.backend.repository.SubjectRepository;
import com.no_student_left_behind.backend.service.AssessmentSchemeService;
import com.no_student_left_behind.backend.service.CatalogScopeService;
import com.no_student_left_behind.backend.service.DepartmentScopeService;
import com.no_student_left_behind.backend.service.DepartmentService;
import com.no_student_left_behind.backend.service.SubjectService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Departments stay apart: a Computer Engineering department admin never sees Information
 * Technology subjects, syllabus units, assessment schemes or the IT department record.
 * Services and repositories are mocks; no database is involved.
 */
@WebMvcTest(controllers = {SubjectController.class, AssessmentSchemeController.class, DepartmentController.class})
@Import({SecurityConfig.class, JwtAuthenticationEntryPoint.class, CatalogScopeService.class})
class DepartmentSeparationWebTest {

    @Autowired private MockMvc mvc;

    @MockBean private CustomUserDetailsService customUserDetailsService;
    @MockBean private JwtTokenProvider jwtTokenProvider;

    @MockBean private SubjectService subjectService;
    @MockBean private AssessmentSchemeService assessmentSchemeService;
    @MockBean private DepartmentService departmentService;
    @MockBean private DepartmentScopeService departmentScopeService;
    @MockBean private DepartmentRepository departmentRepository;
    @MockBean private FacultyProfileRepository facultyProfileRepository;
    @MockBean private FacultySubjectAssignmentRepository assignmentRepository;
    @MockBean private StudentProfileRepository studentProfileRepository;
    @MockBean private SubjectRepository subjectRepository;

    private static final String COMP = "Computer Engineering";
    private static final String IT = "Information Technology";

    private final SubjectResponseDto cs101 = subject(1L, "CS101", COMP);
    private final SubjectResponseDto cs102 = subject(2L, "CS102", COMP);
    private final SubjectResponseDto it101 = subject(3L, "IT101", IT);
    private final SubjectResponseDto it201 = subject(4L, "IT201", IT);

    @BeforeEach
    void data() {
        Department comp = Department.builder().id(1L).name(COMP).code("COMP").build();
        Department it = Department.builder().id(2L).name(IT).code("IT").build();
        when(departmentRepository.findAll()).thenReturn(List.of(comp, it));

        // comp-hod administers Computer Engineering only; idle-hod has no active assignment
        when(departmentScopeService.getUserAuthorizedDepartmentIds("comp-hod")).thenReturn(List.of(1L));
        when(departmentScopeService.getUserAuthorizedDepartmentIds("idle-hod")).thenReturn(List.of());

        List<SubjectResponseDto> all = List.of(cs101, cs102, it101, it201);
        when(subjectService.getAllSubjects()).thenReturn(all);
        when(subjectService.getSubjectsBySemester(3)).thenReturn(all);
        when(subjectService.getSubjectsByDepartment(IT)).thenReturn(List.of(it101, it201));
        for (SubjectResponseDto s : all) {
            when(subjectService.getSubjectById(s.getId())).thenReturn(s);
            when(subjectRepository.findById(s.getId())).thenReturn(Optional.of(
                    Subject.builder().id(s.getId()).code(s.getCode()).department(s.getDepartment()).build()));
        }

        when(assessmentSchemeService.getAllSchemes()).thenReturn(List.of(scheme(11L, cs101), scheme(13L, it101)));
        when(assessmentSchemeService.getSchemeById(13L)).thenReturn(scheme(13L, it101));
        when(assessmentSchemeService.getSchemeById(11L)).thenReturn(scheme(11L, cs101));
        when(assessmentSchemeService.getPublishedSchemeForSubject(1L)).thenReturn(scheme(11L, cs101));
        when(assessmentSchemeService.getPublishedSchemeForSubject(3L)).thenReturn(scheme(13L, it101));

        when(departmentService.getAllDepartments()).thenReturn(List.of(
                DepartmentResponse.builder().id(1L).name(COMP).code("COMP").build(),
                DepartmentResponse.builder().id(2L).name(IT).code("IT").build()));

        // prof: Computer Engineering faculty who also teaches IT201
        FacultyProfile prof = FacultyProfile.builder().id(50L).department(COMP).build();
        when(facultyProfileRepository.findByUserUsername("prof")).thenReturn(Optional.of(prof));
        when(assignmentRepository.findByFacultyProfileId(50L)).thenReturn(List.of(
                FacultySubjectAssignment.builder().facultyProfile(prof)
                        .subject(Subject.builder().id(4L).department(IT).build()).build()));

        when(studentProfileRepository.findByUserUsername("it-student")).thenReturn(Optional.of(
                StudentProfile.builder().id(70L).branch(IT).build()));
    }

    // ------------------------------------------------------------ subjects

    @Test
    void compDeptAdminListsOnlyComputerSubjects() throws Exception {
        call(get("/api/v1/subjects"), "comp-hod", "DEPT_ADMIN")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code", containsInAnyOrder("CS101", "CS102")));
    }

    @Test
    void compDeptAdminGetsNothingWhenAskingForItSubjects() throws Exception {
        call(get("/api/v1/subjects").param("department", IT), "comp-hod", "DEPT_ADMIN")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        call(get("/api/v1/subjects").param("semesterNumber", "3").param("department", IT), "comp-hod", "DEPT_ADMIN")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void compDeptAdminCannotOpenAnItSubjectOrItsSyllabus() throws Exception {
        call(get("/api/v1/subjects/3"), "comp-hod", "DEPT_ADMIN").andExpect(status().isForbidden());
        call(get("/api/v1/subjects/3/topics"), "comp-hod", "DEPT_ADMIN").andExpect(status().isForbidden());
        call(get("/api/v1/subjects/1"), "comp-hod", "DEPT_ADMIN").andExpect(status().isOk());
        call(get("/api/v1/subjects/1/topics"), "comp-hod", "DEPT_ADMIN").andExpect(status().isOk());
    }

    @Test
    void deptAdminWithoutAnActiveAssignmentSeesNoSubjects() throws Exception {
        call(get("/api/v1/subjects"), "idle-hod", "DEPT_ADMIN")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void superAdminSeesEveryDepartment() throws Exception {
        call(get("/api/v1/subjects"), "root", "ADMIN")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4));
        call(get("/api/v1/subjects/3"), "root", "ADMIN").andExpect(status().isOk());
    }

    @Test
    void facultySeeOwnDepartmentPlusSubjectsTheyTeach() throws Exception {
        call(get("/api/v1/subjects"), "prof", "FACULTY")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code", containsInAnyOrder("CS101", "CS102", "IT201")));
        call(get("/api/v1/subjects/3"), "prof", "FACULTY").andExpect(status().isForbidden());
    }

    @Test
    void studentsSeeTheirOwnBranchOnly() throws Exception {
        call(get("/api/v1/subjects"), "it-student", "STUDENT")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code", containsInAnyOrder("IT101", "IT201")));
    }

    // ------------------------------------------------------------ assessment schemes

    @Test
    void compDeptAdminSeesOnlyComputerAssessmentSchemes() throws Exception {
        call(get("/api/v1/assessments/schemes"), "comp-hod", "DEPT_ADMIN")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].subjectCode", containsInAnyOrder("CS101")));
        call(get("/api/v1/assessments/schemes/13"), "comp-hod", "DEPT_ADMIN").andExpect(status().isForbidden());
        call(get("/api/v1/assessments/schemes/published").param("subjectId", "3"), "comp-hod", "DEPT_ADMIN")
                .andExpect(status().isForbidden());
        call(get("/api/v1/assessments/schemes").param("subjectId", "3"), "comp-hod", "DEPT_ADMIN")
                .andExpect(status().isForbidden());
        call(get("/api/v1/assessments/schemes/published").param("subjectId", "1"), "comp-hod", "DEPT_ADMIN")
                .andExpect(status().isOk());
    }

    @Test
    void facultyCanStillOpenTheSchemeOfASubjectTheyTeachElsewhere() throws Exception {
        when(assessmentSchemeService.getPublishedSchemeForSubject(4L)).thenReturn(scheme(14L, it201));
        call(get("/api/v1/assessments/schemes/published").param("subjectId", "4"), "prof", "FACULTY")
                .andExpect(status().isOk());
        call(get("/api/v1/assessments/schemes/published").param("subjectId", "3"), "prof", "FACULTY")
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------ department directory

    @Test
    void compDeptAdminSeesOnlyTheirOwnDepartment() throws Exception {
        call(get("/api/v1/departments"), "comp-hod", "DEPT_ADMIN")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code", containsInAnyOrder("COMP")));
        call(get("/api/v1/departments"), "root", "ADMIN")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    private ResultActions call(MockHttpServletRequestBuilder req, String username, String role) throws Exception {
        return mvc.perform(req.with(user(username).roles(role)));
    }

    private static SubjectResponseDto subject(Long id, String code, String department) {
        return SubjectResponseDto.builder().id(id).code(code).name(code).department(department).build();
    }

    private static AssessmentSchemeResponse scheme(Long id, SubjectResponseDto s) {
        return AssessmentSchemeResponse.builder().id(id).subjectId(s.getId()).subjectCode(s.getCode())
                .department(s.getDepartment()).build();
    }
}
