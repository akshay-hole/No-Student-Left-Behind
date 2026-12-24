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

    @NotBlank
    @jakarta.validation.constraints.Size(max = 20)
    private String academicYear;

    @Builder.Default
    private String calculationMethod = "RAW_SUM"; // 'RAW_SUM', 'WEIGHTED_PERCENTAGE', 'BEST_OF_N'

    @NotNull
    @jakarta.validation.constraints.DecimalMin("0")
    @jakarta.validation.constraints.DecimalMax("100")
    private BigDecimal overallPassingPercentage;

    @NotNull
    @jakarta.validation.constraints.DecimalMin("0")
    @jakarta.validation.constraints.DecimalMax("100")
    private BigDecimal remediationThresholdPercentage;

    @Builder.Default
    private String status = "PUBLISHED"; // 'DRAFT', 'PUBLISHED'
}
