package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** A catalogue entry as staff see it, with how many students are at each progress stage. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OpportunityAdminDto {
    private Long id;
    private String title;
    private String provider;
    private String category;
    private String domain;
    private String description;
    private String badgeText;
    private String externalUrl;
    private LocalDate deadlineDate;
    private boolean expired;
    private Integer advisoryPointsReward;
    private Integer estimatedHours;
    private Long subjectId;
    private String subjectCode;
    private String subjectName;
    private List<Long> topicIds;
    private List<String> topicTitles;
    /** Department whose students see it; null = all departments. */
    private String department;
    private boolean active;
    private String createdBy;
    private String updatedBy;
    private LocalDateTime updatedAt;
    /** Status -> number of students (SAVED, ENROLLED, COMPLETION_SUBMITTED, VERIFIED, REJECTED). */
    private Map<String, Long> progressCounts;
}
