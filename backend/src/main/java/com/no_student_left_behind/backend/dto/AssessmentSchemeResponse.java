package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssessmentSchemeResponse {
    private Long id;
    private Long subjectId;
    private String subjectCode;
    private String subjectName;
    private String department;
    private Integer semesterNumber;
    private String schemeName;
    private String academicYear;
    private String calculationMethod;
    private BigDecimal totalMaxMarks;
    private BigDecimal overallPassingPercentage;
    private BigDecimal remediationThresholdPercentage;
    private String status;
    private List<AssessmentComponentResponse> components;
}
