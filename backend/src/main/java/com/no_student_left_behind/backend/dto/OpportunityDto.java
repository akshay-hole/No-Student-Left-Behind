package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/**
 * A learning opportunity as a student sees it. Relevance is explained with concrete reasons
 * taken from the student's recorded weak topics and marks; there is no invented match score.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OpportunityDto {
    private Long id;
    private String title;
    private String provider;
    private String category;
    private String badge;
    private String domain;
    private String description;
    private String externalUrl;
    /** Human label, e.g. "Closes 28 Nov 2026". */
    private String deadline;
    private LocalDate deadlineDate;
    private boolean expired;
    private Integer points;
    private Integer estimatedHours;
    private Long subjectId;
    private String subjectCode;
    private String subjectName;
    private List<String> topicTitles;
    private String department;

    /** WEAK_TOPIC, SUBJECT_GAP, CURRENT_SUBJECT, GENERAL or OTHER. */
    private String relevance;
    private List<String> matchReasons;

    /** The student's own progress: null, SAVED, ENROLLED, COMPLETION_SUBMITTED, VERIFIED or REJECTED. */
    private String progressStatus;
    private String evidenceUrl;
    private String studentNote;
    private String reviewerNote;
    private Integer pointsAwarded;
}
