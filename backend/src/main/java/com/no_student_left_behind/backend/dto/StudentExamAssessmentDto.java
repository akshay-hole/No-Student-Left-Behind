package com.no_student_left_behind.backend.dto;

import lombok.*;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentExamAssessmentDto {
    private Long studentProfileId;
    private Long subjectId;
    private String subjectCode;
    private String subjectName;
    private String instructorName;
    private String examType;
    private String examDisplayName;
    private Double maxMarks;
    private Double obtainedMarks;
    private Double percentage;
    private Boolean scoredBelow70;
    private Boolean remedialAssigned;
    private Boolean remedialRequired;
    private Long taskId;
    private Long assignmentId;
    private String assignmentTitle;
    private String assignmentDescription;
    private List<String> questions;
    private Integer pointsReward;
    private String status; // 'NONE', 'PENDING', 'SUBMITTED_FOR_REVIEW', 'COMPLETED_VERIFIED'
    private String evaluationState; // 'RECORDED', 'PENDING', 'ABSENT', 'EXEMPT', 'NOT_RECORDED', 'NOT_CONFIGURED'
    private Boolean isPhysicallyVerified;
    private String verifiedByFacultyName;
    private String verificationRemarks;
    private LocalDate dueDate;
}
