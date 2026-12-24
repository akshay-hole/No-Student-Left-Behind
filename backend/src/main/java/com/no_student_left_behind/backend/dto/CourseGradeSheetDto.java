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
public class CourseGradeSheetDto {
    private Long subjectId;
    private String subjectCode;
    private String subjectName;
    private Integer semesterNumber;
    private String yearCode;
    private String division;

    private Double classAverage;
    private Integer totalStudents;
    private Integer atRiskCount;

    private List<StudentGradeRowDto> rows;
    private Integer evaluatedStudents;
}
