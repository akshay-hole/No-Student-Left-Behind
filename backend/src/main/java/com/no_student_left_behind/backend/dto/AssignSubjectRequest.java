package com.no_student_left_behind.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssignSubjectRequest {
    @NotBlank(message = "Faculty username is required")
    private String facultyUsername;

    @NotNull(message = "Subject ID is required")
    private Long subjectId;

    @Builder.Default
    private String division = "Div A";

    @Builder.Default
    private String academicYear = "AY 2025-2026";
}
