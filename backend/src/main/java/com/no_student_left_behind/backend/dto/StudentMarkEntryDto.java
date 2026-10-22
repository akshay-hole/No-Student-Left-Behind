package com.no_student_left_behind.backend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentMarkEntryDto {
    @NotNull(message = "Student Profile ID is required")
    private Long studentProfileId;
    private String studentRollNumber;
    private String studentName;
    @NotNull(message = "Obtained marks is required")
    private Double obtainedMarks;
    private String remarks;
    private Double maxMarks;
    private Long topicId;
}
