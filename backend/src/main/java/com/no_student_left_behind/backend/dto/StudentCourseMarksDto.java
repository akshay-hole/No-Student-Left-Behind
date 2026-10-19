package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentCourseMarksDto {
    private Long subjectId;
    private String subjectCode;
    private String subjectName;
    private Integer semesterNumber;
    private String yearCode;
    private String instructorName;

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

    private Double totalObtained;
    private Double totalMax;
    private Double overallPercentage;
    private String grade;
    private String standing; // 'Cleared CIE', 'Backlog Risk'

    private Long weakTopicId;
    private String weakTopicName;
    private Boolean remedialDrillRequired;
}
