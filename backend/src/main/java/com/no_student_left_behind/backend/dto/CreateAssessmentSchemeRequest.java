package com.no_student_left_behind.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateAssessmentSchemeRequest {
    @NotNull(message = "Subject ID is required")
    private Long subjectId;

    @NotBlank(message = "Scheme name is required")
    private String schemeName;

    @Builder.Default
    private String academicYear = "AY 2025-2026";

    @Builder.Default
    private String calculationMethod = "RAW_SUM"; // 'RAW_SUM', 'WEIGHTED_PERCENTAGE', 'BEST_OF_N'

    @Builder.Default
    private BigDecimal totalMaxMarks = BigDecimal.valueOf(100.00);

    @Builder.Default
    private BigDecimal overallPassingPercentage = BigDecimal.valueOf(40.00);

    @Builder.Default
    private BigDecimal remediationThresholdPercentage = BigDecimal.valueOf(50.00);

    @Builder.Default
    private String status = "PUBLISHED"; // 'DRAFT', 'PUBLISHED'
}
