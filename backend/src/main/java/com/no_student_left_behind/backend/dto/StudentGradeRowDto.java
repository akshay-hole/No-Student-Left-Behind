package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import java.util.List;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentGradeRowDto {
    private Long studentProfileId;
    private String rollNumber;
    private String name;
    private String division;

    private Double totalScore;
    private Double maxTotal;
    private Double percentage;
    private String grade; // 'O', 'A+', 'A', 'B', 'C', 'F'
    private Boolean isAtRisk;
    private String weakTopicAlert;
    private List<AssessmentComponentScoreDto> components;
    private String standing;
}
