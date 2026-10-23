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
public class UpdateAssessmentComponentRequest {
    private String displayName;
    private String category;
    private BigDecimal maxRawMarks;
    private BigDecimal weightagePercent;
    private BigDecimal passingMarks;
    private Boolean isMandatory;
    private Boolean isActive;
}
