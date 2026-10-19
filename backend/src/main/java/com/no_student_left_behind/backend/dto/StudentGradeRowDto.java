package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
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

    private Double unitTest1;
    private Double unitTest1Max;

    private Double inSem;
    private Double inSemMax;

    private Double unitTest2;
    private Double unitTest2Max;

    private Double termWork;
    private Double termWorkMax;

    private Double prelim;
    private Double prelimMax;

    private Double totalScore;
    private Double maxTotal;
    private Double percentage;
    private String grade; // 'O', 'A+', 'A', 'B', 'C', 'F'
    private Boolean isAtRisk;
    private String weakTopicAlert;
}
