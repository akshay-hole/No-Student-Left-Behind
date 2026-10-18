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
public class FacultySubjectAssignmentDto {
    private Long assignmentId;
    private Long facultyId;
    private String facultyName;
    private Long subjectId;
    private String subjectCode;
    private String subjectName;
    private String department;
    private Integer semesterNumber;
    private String yearCode;
    private String division;
    private String academicYear;
    private Boolean isPrimaryInstructor;
    private List<SyllabusTopicDto> topics;
}
