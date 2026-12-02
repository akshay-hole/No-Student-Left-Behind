package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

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
    private Integer credits;
    private Double gradePoint;

    // Legacy fixed component fields (kept for backward compatibility)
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

    // Evaluated aggregates
    private Double totalObtained;
    private Double totalMax;
    private Double overallPercentage;
    private String grade;
    private String standing; // 'Cleared CIE', 'Backlog Risk', 'Pending Evaluation', 'Absent'
    private String assessmentStatus; // 'RECORDED', 'PENDING', 'ABSENT', 'EXEMPT'

    // Attendance
    private Double attendancePercentage;
    private Boolean hasAttendanceDeficit;

    // Remediation linkage
    private Long weakTopicId;
    private String weakTopicName;
    private Boolean remedialDrillRequired;

    // Dynamic assessment scheme support
    private String calculationMethod; // 'RAW_SUM', 'WEIGHTED_PERCENTAGE', 'BEST_OF_N'
    @Builder.Default
    private List<AssessmentComponentScoreDto> components = new ArrayList<>();
}
