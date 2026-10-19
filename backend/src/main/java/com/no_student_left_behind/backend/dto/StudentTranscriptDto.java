package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentTranscriptDto {
    private Long studentProfileId;
    private String rollNumber;
    private String studentName;
    private String branch;
    private String currentYearCode;
    private Integer currentSemester;
    private Double currentCgpa;
    private Integer totalAdvisoryPoints;
    private String academicStanding; // 'Good Standing', 'Attention Needed', 'Critical At-Risk'

    private List<StudentCourseMarksDto> courses;
}
