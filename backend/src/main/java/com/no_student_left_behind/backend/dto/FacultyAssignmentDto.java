package com.no_student_left_behind.backend.dto;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FacultyAssignmentDto {
    private Long id;
    private String title;
    private Long subjectId;
    private String subjectCode;
    private String subjectName;
    private String facultyName;
    private String assignmentType; // 'TEST_LINKED' or 'GENERAL'
    private String examType; // Published assessment component code.
    private String description;
    private List<String> questions;
    private Integer totalQuestions;
    private Integer pointsReward;
    private LocalDate dueDate;
    private String dueTimeStr;
    private Integer assignedStudentsCount;
    private Integer completedCount;
    private LocalDateTime createdAt;
}
