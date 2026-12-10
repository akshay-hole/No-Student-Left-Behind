package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** A student's completion claim waiting for (or after) staff review. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OpportunityClaimDto {
    private Long id;
    private String status;
    private Long studentProfileId;
    private String studentName;
    private String rollNumber;
    private String branch;
    private Long opportunityId;
    private String opportunityTitle;
    private String provider;
    private String category;
    private String subjectName;
    private Integer points;
    private String evidenceUrl;
    private String studentNote;
    private LocalDateTime submittedAt;
    private String reviewerNote;
    private String reviewedBy;
    private LocalDateTime reviewedAt;
    private Integer pointsAwarded;
}
