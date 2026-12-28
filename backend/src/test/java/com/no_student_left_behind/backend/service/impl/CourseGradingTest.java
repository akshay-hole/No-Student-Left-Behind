package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.config.InstitutionalPolicyProperties;
import com.no_student_left_behind.backend.dto.StudentCourseMarksDto;
import com.no_student_left_behind.backend.entity.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CourseGradingTest {
    private AssessmentComponent component(String code, int weight) {
        return AssessmentComponent.builder().componentCode(code).maxRawMarks(BigDecimal.valueOf(20))
                .passingMarks(BigDecimal.valueOf(8)).weightagePercent(BigDecimal.valueOf(weight)).build();
    }

    private ExamAssessmentScore score(String code, String status, Double value) {
        return ExamAssessmentScore.builder().examType(code).status(status).obtainedMarks(value).maxMarks(20d).build();
    }

    private StudentCourseMarksDto evaluate(String method, ExamAssessmentScore... scores) {
        var scheme = AssessmentScheme.builder().calculationMethod(method)
                .components(List.of(component("A", 20), component("B", 80))).build();
        return CourseGrading.evaluate(Subject.builder().name("Algebra").build(), List.of(scores),
                scheme, new InstitutionalPolicyProperties());
    }

    @Test
    void weightedAndRawTotalsUseDifferentDenominators() {
        var a = score("A", "SUBMITTED", 20d);
        var b = score("B", "SUBMITTED", 10d);
        assertEquals(60d, evaluate("WEIGHTED_PERCENTAGE", a, b).getOverallPercentage());
        assertEquals(75d, evaluate("RAW_SUM", a, b).getOverallPercentage());
    }

    @Test
    void absenceCountsAsZeroAndExemptionsRemoveWeight() {
        var a = score("A", "ABSENT", null);
        var b = score("B", "SUBMITTED", 20d);
        assertEquals("F", evaluate("RAW_SUM", a, b).getGrade());
        assertEquals(50d, evaluate("RAW_SUM", a, b).getOverallPercentage());
        assertEquals("AB", evaluate("RAW_SUM", a, score("B", "ABSENT", null)).getGrade());
        var exempt = score("A", "EXEMPT", null);
        assertEquals(100d, evaluate("WEIGHTED_PERCENTAGE", exempt, b).getOverallPercentage());
        assertEquals("EX", evaluate("RAW_SUM", exempt, score("B", "EXEMPT", null)).getGrade());
    }

    @Test
    void missingOrPendingRequiredMarksPreventFinalGrade() {
        var a = score("A", "SUBMITTED", 20d);
        assertNull(evaluate("RAW_SUM", a).getOverallPercentage());
        assertEquals("PENDING", evaluate("RAW_SUM", a, score("B", "PENDING", 0d)).getGrade());
    }

    @Test
    void pendingCoursesDoNotBecomeZeroScoreCareerEvidence() {
        var transcript = com.no_student_left_behind.backend.dto.StudentTranscriptDto.builder()
                .courses(List.of(evaluate("RAW_SUM"))).build();
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        var service = new AiServiceImpl(mapper, new AiRouter(mapper), null, null);
        assertEquals("Insufficient academic data", service.generateCareerRecommendation(transcript, true).getRoleTitle());
    }


    @Test
    void unconfiguredAndInactiveAssessmentsCannotCreateGrades() {
        var subject = Subject.builder().name("Algebra").build();
        var scores = List.of(score("OLD", "SUBMITTED", 20d));
        var policy = new InstitutionalPolicyProperties();
        var missing = CourseGrading.evaluate(subject, scores, null, policy);
        assertTrue(missing.getComponents().isEmpty());
        assertNull(missing.getOverallPercentage());
        var old = component("OLD", 100);
        old.setIsActive(false);
        var scheme = AssessmentScheme.builder().components(List.of(old)).build();
        assertTrue(CourseGrading.evaluate(subject, scores, scheme, policy).getComponents().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> scheme.requireActiveComponent("OLD"));
    }

}
