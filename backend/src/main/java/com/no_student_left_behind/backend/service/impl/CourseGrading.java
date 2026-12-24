package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.config.InstitutionalPolicyProperties;
import com.no_student_left_behind.backend.dto.AssessmentComponentScoreDto;
import com.no_student_left_behind.backend.dto.StudentCourseMarksDto;
import com.no_student_left_behind.backend.entity.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** One course calculation used by both academic history and the faculty grade sheet. */
final class CourseGrading {
    private CourseGrading() {}

    static double threshold(AssessmentScheme scheme, InstitutionalPolicyProperties policy) {
        return scheme != null && scheme.getRemediationThresholdPercentage() != null
                ? scheme.getRemediationThresholdPercentage().doubleValue() : policy.getGapRemediationThresholdPercentage();
    }

    static StudentCourseMarksDto evaluate(Subject subject, List<ExamAssessmentScore> scores,
                                         AssessmentScheme scheme, InstitutionalPolicyProperties policy) {
        Map<String, ExamAssessmentScore> byCode = scores.stream().collect(Collectors.toMap(
                s -> s.getExamType().toUpperCase(Locale.ROOT), Function.identity(), (a, b) -> b));
        var definitions = scheme == null ? List.<AssessmentComponent>of() : scheme.activeComponents();
        var course = StudentCourseMarksDto.builder().subjectId(subject.getId()).subjectCode(subject.getCode())
                .subjectName(subject.getName()).credits(subject.getCredits())
                .calculationMethod(scheme == null ? null : scheme.getCalculationMethod())
                .remedialDrillRequired(false).build();
        for (AssessmentComponent c : definitions) {
            String code = c.getComponentCode().toUpperCase(Locale.ROOT);
            var entry = component(c, byCode.get(code));
            course.getComponents().add(entry);
        }

        var components = course.getComponents();
        var evaluated = components.stream().filter(c -> c.getObtainedMarks() != null).toList();
        if (!components.isEmpty() && components.stream().allMatch(c -> "EXEMPT".equals(c.getStatus()))) {
            course.setAssessmentStatus("EXEMPT");
            course.setGrade("EX");
            course.setStanding("Exempted");
            return course;
        }
        course.setAssessmentStatus("PENDING");
        course.setGrade("PENDING");
        course.setStanding("Pending Evaluation");
        if (evaluated.isEmpty() || components.stream().anyMatch(c ->
                Boolean.TRUE.equals(c.getIsMandatory()) && "PENDING".equals(c.getStatus()))) return course;

        boolean weighted = "WEIGHTED_PERCENTAGE".equalsIgnoreCase(course.getCalculationMethod());
        BigDecimal numerator = BigDecimal.ZERO, denominator = BigDecimal.ZERO;
        for (var item : evaluated) {
            BigDecimal share = weighted ? item.getWeightagePercent() : item.getMaxMarks();
            if (share == null || share.signum() < 0) throw new IllegalStateException("Invalid assessment weight");
            numerator = numerator.add(weighted
                    ? item.getObtainedMarks().multiply(share).divide(item.getMaxMarks(), 12, RoundingMode.HALF_UP)
                    : item.getObtainedMarks());
            denominator = denominator.add(share);
        }
        if (denominator.signum() == 0) return course;
        double pct = numerator.movePointRight(2).divide(denominator, 1, RoundingMode.HALF_UP).doubleValue();
        course.setTotalObtained(numerator.setScale(2, RoundingMode.HALF_UP).doubleValue());
        course.setTotalMax(denominator.doubleValue());
        course.setOverallPercentage(pct);
        boolean absent = evaluated.stream().allMatch(c -> "ABSENT".equals(c.getStatus()));
        boolean failed = evaluated.stream().anyMatch(c -> Boolean.TRUE.equals(c.getIsMandatory()) && Boolean.FALSE.equals(c.getIsPassed()));
        double pass = scheme != null && scheme.getOverallPassingPercentage() != null
                ? scheme.getOverallPassingPercentage().doubleValue() : policy.getStandardPassingPercentage();
        boolean cleared = !absent && !failed && pct >= pass;
        course.setAssessmentStatus(absent ? "ABSENT" : "RECORDED");
        course.setStanding(absent ? "Absent - Reassessment Required" : cleared ? "Cleared CIE" : "Backlog Risk");
        double points = !cleared ? 0 : pct >= 85 ? 10 : pct >= 75 ? 9 : pct >= 65 ? 8 : pct >= 55 ? 7 : pct >= 50 ? 6 : 5;
        course.setGradePoint(points);
        course.setGrade(absent ? "AB" : switch ((int) points) {
            case 10 -> "O"; case 9 -> "A+"; case 8 -> "A"; case 7 -> "B+"; case 6 -> "B"; case 5 -> "C"; default -> "F";
        });
        double threshold = threshold(scheme, policy);
        if (absent || pct < threshold) {
            course.setRemedialDrillRequired(true);
            course.setWeakTopicName(subject.getName() + " (< " + threshold + "% benchmark)");
        }
        return course;
    }

    static AssessmentComponentScoreDto component(AssessmentComponent c, ExamAssessmentScore s) {
        BigDecimal max = c.getMaxRawMarks();
        if (max == null || max.signum() <= 0) throw new IllegalStateException("Invalid maximum for " + c.getComponentCode());
        var item = AssessmentComponentScoreDto.builder().componentCode(c.getComponentCode()).displayName(c.getDisplayName())
                .category(c.getCategory()).maxMarks(max).passingMarks(c.getPassingMarks()).weightagePercent(c.getWeightagePercent())
                .isMandatory(c.getIsMandatory()).status("PENDING").build();
        if (s == null) return item;
        item.setRemarks(s.getRemarks());
        if (Boolean.TRUE.equals(s.getIsExempt()) || "EXEMPT".equalsIgnoreCase(s.getStatus())) {
            item.setStatus("EXEMPT");
            return item;
        }
        boolean absent = Boolean.TRUE.equals(s.getIsAbsent()) || "ABSENT".equalsIgnoreCase(s.getStatus());
        if (!absent && ("PENDING".equalsIgnoreCase(s.getStatus()) || s.getObtainedMarks() == null)) return item;
        BigDecimal marks = absent ? BigDecimal.ZERO : BigDecimal.valueOf(s.getObtainedMarks());
        // Historical assessments may have used a different maximum.
        if (s.getMaxMarks() != null && s.getMaxMarks() > 0) {
            marks = marks.multiply(max).divide(BigDecimal.valueOf(s.getMaxMarks()), 8, RoundingMode.HALF_UP);
        }
        item.setStatus(absent ? "ABSENT" : "RECORDED");
        item.setObtainedMarks(marks.stripTrailingZeros());
        item.setPercentage(marks.movePointRight(2).divide(max, 1, RoundingMode.HALF_UP));
        item.setIsPassed(!absent && (c.getPassingMarks() == null || marks.compareTo(c.getPassingMarks()) >= 0));
        return item;
    }
}
