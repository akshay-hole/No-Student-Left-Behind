package com.no_student_left_behind.backend;

import com.no_student_left_behind.backend.config.AcademicCalendar;
import com.no_student_left_behind.backend.config.InstitutionalPolicyProperties;
import com.no_student_left_behind.backend.service.FacultyInsightsService;
import com.no_student_left_behind.backend.service.FacultyInsightsService.RiskInput;
import com.no_student_left_behind.backend.service.FacultyInsightsService.RiskLevel;
import com.no_student_left_behind.backend.service.FacultyInsightsService.RiskResult;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class FacultyRiskRulesTest {

    private final InstitutionalPolicyProperties policy = new InstitutionalPolicyProperties(); // defaults: 75/65 att, 6.0/5.0 CGPA, 3 topics

    private RiskResult eval(Double att, int weak, Double cgpa, int overdue) {
        return FacultyInsightsService.evaluateRisk(new RiskInput(att, weak, cgpa, overdue), policy);
    }

    @Test
    void healthyStudentIsNotFlagged() {
        RiskResult r = eval(88.0, 0, 8.1, 0);
        assertEquals(RiskLevel.OK, r.level());
        assertTrue(r.reasons().isEmpty());
        assertEquals("NONE", r.primaryCategory());
    }

    @Test
    void missingDataNeverTriggersAFlag() {
        assertEquals(RiskLevel.OK, eval(null, 0, null, 0).level());
        assertEquals(RiskLevel.OK, eval(null, 0, 0.0, 0).level()); // CGPA 0 = not yet computed
    }

    @Test
    void attendanceBands() {
        assertEquals(RiskLevel.WARNING, eval(70.0, 0, null, 0).level());
        assertEquals(RiskLevel.CRITICAL, eval(60.0, 0, null, 0).level());
        assertEquals(RiskLevel.OK, eval(75.0, 0, null, 0).level());
    }

    @Test
    void weakTopicBands() {
        assertEquals(RiskLevel.WARNING, eval(null, 1, null, 0).level());
        assertEquals(RiskLevel.CRITICAL, eval(null, 3, null, 0).level());
    }

    @Test
    void cgpaBands() {
        assertEquals(RiskLevel.WARNING, eval(null, 0, 5.5, 0).level());
        assertEquals(RiskLevel.CRITICAL, eval(null, 0, 4.9, 0).level());
    }

    @Test
    void overdueTasksAreAWarning() {
        RiskResult r = eval(null, 0, null, 2);
        assertEquals(RiskLevel.WARNING, r.level());
        assertEquals("TASKS", r.primaryCategory());
    }

    @Test
    void criticalReasonsComeFirst() {
        RiskResult r = eval(70.0, 0, 4.5, 1); // warning attendance, critical CGPA, warning tasks
        assertEquals(RiskLevel.CRITICAL, r.level());
        assertEquals("CGPA", r.primaryCategory());
        assertEquals(3, r.reasons().size());
    }

    @Test
    void academicYearRunsJuneToMay() {
        assertEquals("AY 2026-2027", AcademicCalendar.academicYearLabel(LocalDate.of(2026, 12, 9)));
        assertEquals("AY 2026-2027", AcademicCalendar.academicYearLabel(LocalDate.of(2026, 6, 1)));
        assertEquals("AY 2025-2026", AcademicCalendar.academicYearLabel(LocalDate.of(2026, 5, 31)));
    }
}
