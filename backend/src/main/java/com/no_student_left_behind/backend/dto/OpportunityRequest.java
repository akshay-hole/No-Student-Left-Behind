package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/** Create / edit a learning opportunity in the catalogue. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OpportunityRequest {
    private String title;
    private String provider;
    /** COURSE, CERTIFICATION, WEBINAR, WORKSHOP, BOOTCAMP, INTERNSHIP, HACKATHON or RESEARCH. */
    private String category;
    private String domain;
    private String description;
    private String badgeText;
    private String externalUrl;
    private LocalDate deadlineDate;
    private Integer advisoryPointsReward;
    private Integer estimatedHours;
    /** Optional subject; when set, the department is taken from the subject. */
    private Long subjectId;
    /** Optional topics of {@link #subjectId}. */
    private List<Long> topicIds;
    /** Only for opportunities without a subject: limit to one department (null = everyone, admins only). */
    private String department;
}
