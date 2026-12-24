package com.no_student_left_behind.backend.dto;

import jakarta.validation.constraints.DecimalMin;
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
public class CreateAssessmentComponentRequest {
    @NotBlank(message = "Component code is required")
    @jakarta.validation.constraints.Size(max = 50)
    private String componentCode;

    @NotBlank(message = "Display name is required")
    private String displayName;

    @NotBlank(message = "Category is required")
    private String category; // 'THEORY_INTERNAL', 'PRACTICAL_VIVA', 'TERM_WORK', 'SUMMATIVE'

    @NotNull(message = "Maximum raw marks are required")
    @DecimalMin(value = "1.0", message = "Maximum marks must be at least 1.0")
    private BigDecimal maxRawMarks;

    @NotNull
    @DecimalMin("0")
    private BigDecimal weightagePercent;

    @NotNull
    @DecimalMin("0")
    private BigDecimal passingMarks;

    @Builder.Default
    private Boolean isMandatory = true;
}
