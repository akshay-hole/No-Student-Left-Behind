package com.no_student_left_behind.backend;

import com.no_student_left_behind.backend.dto.DemoSeedResultDto;
import com.no_student_left_behind.backend.entity.StudentProfile;
import com.no_student_left_behind.backend.repository.StudentProfileRepository;
import com.no_student_left_behind.backend.security.JwtTokenProvider;
import com.no_student_left_behind.backend.service.DemoDataSeederService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@org.springframework.test.context.jdbc.Sql("/assessment-fixtures.sql")
@SpringBootTest
@AutoConfigureMockMvc
public class DemoDataSeederTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private DemoDataSeederService demoDataSeederService;

    @Autowired
    private StudentProfileRepository studentProfileRepository;

    private String adminToken;
    private String studentToken;

    @BeforeEach
    void setUp() {
        adminToken = jwtTokenProvider.generateTokenFromUsername("admin");
        studentToken = jwtTokenProvider.generateTokenFromUsername("ananya");
    }

    @Test
    @DisplayName("Dry-run preview mode reports accurate projections without mutating database")
    void testDryRunPreviewMode() {
        DemoSeedResultDto preview = demoDataSeederService.previewDemoSeed();
        assertNotNull(preview);
        assertTrue(preview.isDryRun());
        assertEquals(200, preview.getTotalDemoStudents());
        assertEquals(50, preview.getStudentsPerAcademicYear().get("FE"));
        assertEquals(50, preview.getStudentsPerAcademicYear().get("SE"));
        assertEquals(50, preview.getStudentsPerAcademicYear().get("TE"));
        assertEquals(50, preview.getStudentsPerAcademicYear().get("BE"));

        for (int sem = 1; sem <= 8; sem++) {
            assertEquals(25, preview.getStudentsPerSemester().get(sem), "Expected 25 students in semester " + sem);
        }
    }

    @Test
    @DisplayName("Execute demo seed creates exactly 200 synthetic students with complete longitudinal records")
    void testExecuteDemoSeedAndVerify() {
        // Execute seeding
        DemoSeedResultDto result = demoDataSeederService.executeDemoSeed(false);
        assertNotNull(result);
        assertTrue(result.isSuccess());
        assertFalse(result.isDryRun());

        // Perform strict database verification
        DemoSeedResultDto verification = demoDataSeederService.verifyDemoSeedData();
        assertNotNull(verification);
        assertTrue(verification.isSuccess());

        // 1. Total demo students: exactly 200
        assertEquals(200, verification.getTotalDemoStudents(), "Total demo students must be exactly 200");

        // 2. Academic year distribution: 50 each
        Map<String, Long> byYear = verification.getStudentsPerAcademicYear();
        assertEquals(50, byYear.get("FE"), "FE students count must be 50");
        assertEquals(50, byYear.get("SE"), "SE students count must be 50");
        assertEquals(50, byYear.get("TE"), "TE students count must be 50");
        assertEquals(50, byYear.get("BE"), "BE students count must be 50");

        // 3. Semester distribution: 25 each across 1..8
        Map<Integer, Long> bySem = verification.getStudentsPerSemester();
        for (int s = 1; s <= 8; s++) {
            assertEquals(25, bySem.get(s), "Semester " + s + " must have exactly 25 demo students");
        }

        // 4. Data integrity validations
        assertEquals(0, verification.getDuplicateUsernamesCount(), "Duplicate usernames must be 0");
        assertEquals(0, verification.getDuplicateRollNumbersCount(), "Duplicate roll numbers must be 0");
        assertEquals(0, verification.getOrphanedRecordsCount(), "Orphaned records must be 0");
        assertEquals(0, verification.getMissingSemestersCount(), "Students missing semester must be 0");

        // 5. Associated records must be fully populated
        assertTrue(verification.getSubjectEnrollmentsCount() > 0, "Subject enrollments must be populated");
        assertTrue(verification.getAcademicRecordsCount() > 0, "Academic records must be populated");
        assertTrue(verification.getExamMarksCount() > 0, "Exam assessment scores must be populated");
        assertTrue(verification.getAttendanceRecordsCount() > 0, "Attendance records must be populated");
        assertTrue(verification.getRemedialAssignmentsCount() > 0, "Remedial assignments must be populated for scores < 70%");

        // 6. Test Idempotency: re-running seeder must NOT duplicate records
        DemoSeedResultDto secondRun = demoDataSeederService.executeDemoSeed(false);
        DemoSeedResultDto secondVerification = demoDataSeederService.verifyDemoSeedData();
        assertEquals(200, secondVerification.getTotalDemoStudents(), "Re-running seeder must remain exactly 200 demo students");
        assertEquals(0, secondVerification.getDuplicateUsernamesCount(), "Must have 0 duplicate usernames after re-run");
    }

    @Test
    @DisplayName("Admin controller endpoints for demo seeder are protected and accessible to ADMIN")
    void testAdminControllerEndpoints() throws Exception {
        // Preview endpoint as Admin
        mockMvc.perform(get("/api/v1/admin/demo-seeder/preview")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDemoStudents").value(200))
                .andExpect(jsonPath("$.dryRun").value(true));

        // Verify endpoint as Admin
        mockMvc.perform(get("/api/v1/admin/demo-seeder/verify")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // Student unauthorized access receives 403 Forbidden
        mockMvc.perform(post("/api/v1/admin/demo-seeder/execute")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }
}

