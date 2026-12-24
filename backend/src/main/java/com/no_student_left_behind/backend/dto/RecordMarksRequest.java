package com.no_student_left_behind.backend.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecordMarksRequest {
    @NotNull(message = "Subject ID is required")
    private Long subjectId;

    @NotNull(message = "Topic ID is required")
    private Long topicId;

    @jakarta.validation.constraints.NotBlank(message = "Assessment component is required")
    private String examType;

    // Optional compatibility check for clients editing a previously loaded sheet.
    private Double maxMarks;

    @Builder.Default
    private String academicYear = "AY 2025-2026";

    @NotEmpty(message = "At least one student mark entry is required")
    private List<StudentMarkEntryDto> entries;
}
