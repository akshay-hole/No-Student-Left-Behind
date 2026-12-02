package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssessmentComponentScoreDto {
    private String componentCode;
    private String displayName;
    private String category;
    private BigDecimal maxMarks;
    private BigDecimal obtainedMarks;
    private BigDecimal percentage;
    private BigDecimal weightagePercent;
    private String status; // 'RECORDED', 'PENDING', 'ABSENT', 'EXEMPT'
    private Boolean isMandatory;
    private BigDecimal passingMarks;
    private Boolean isPassed;
    private String remarks;
}

