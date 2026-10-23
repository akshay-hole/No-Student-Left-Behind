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
    private Double obtainedMarks;
    private String remarks;
    private Double maxMarks;
    private Long topicId;
    @Builder.Default
    private Boolean isAbsent = false;
    @Builder.Default
    private Boolean isExempt = false;
    private String status; // 'PRESENT', 'ABSENT', 'EXEMPT', 'PENDING'
    private Double normalizedScore;
    private Double weightedScore;
}
