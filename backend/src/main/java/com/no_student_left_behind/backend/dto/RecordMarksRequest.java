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

    @NotNull(message = "Exam type is required")
    private String examType; // 'UNIT_TEST_1', 'IN_SEM', 'UNIT_TEST_2', 'TERM_WORK', 'PRELIM'

    @NotNull(message = "Max marks is required")
    private Double maxMarks;

    @Builder.Default
    private String academicYear = "AY 2025-2026";

    @NotEmpty(message = "At least one student mark entry is required")
    private List<StudentMarkEntryDto> entries;
}
