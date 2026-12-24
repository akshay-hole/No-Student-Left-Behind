package com.no_student_left_behind.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FacultyAssignmentUploadRequest {

    @NotNull(message = "Subject ID is required")
    private Long subjectId;

    /**
     * "TEST_LINKED" or "GENERAL"
     */
    @Builder.Default
    private String assignmentType = "TEST_LINKED";

    /**
     * Test-linked assignments reference the published component code.
     */
    private String examType;

    @NotBlank(message = "Assignment title is required")
    private String title;

    private String description;

    private List<String> questions;

    private LocalDate dueDate;

    @Builder.Default
    private Integer pointsReward = 100;
}
