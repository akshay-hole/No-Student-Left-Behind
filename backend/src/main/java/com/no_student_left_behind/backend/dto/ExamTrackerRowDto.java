package com.no_student_left_behind.backend.dto;

import lombok.*;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamTrackerRowDto {
    private Long studentProfileId;
    private String rollNumber;
    private String name;
    private String currentYearCode; // e.g. "FE", "SE", "TE", "BE"
    private Integer semester;       // e.g. 1, 3, 5, 7
    private String branch;         // e.g. "Computer Engineering"
    private String division;
    private Long subjectId;
    private String subjectCode;
    private String subjectName;
    private String examType;
    private String assessmentComponentName;
    private Double maxMarks;
    private Double obtainedMarks;
    private Double percentage;
    private Double attendance;
    private String evaluationState; // 'RECORDED', 'NOT_RECORDED', 'NOT_ENROLLED', 'ABSENT', 'EXEMPT', 'PENDING'
    private Boolean isEnrolled;
    private Boolean scoredBelow70;
    private Boolean remedialEligible;
    private Long taskId;
    private Long assignmentId;
    private String assignmentTitle;
    private String assignmentStatus; // 'NOT_ASSIGNED', 'PENDING', 'SUBMITTED_FOR_REVIEW', 'COMPLETED_VERIFIED'
    private Boolean isPhysicallyVerified;
    private String verifiedByFacultyName;
    private String verificationRemarks;
    private LocalDate dueDate;
    private List<String> questions;
}
