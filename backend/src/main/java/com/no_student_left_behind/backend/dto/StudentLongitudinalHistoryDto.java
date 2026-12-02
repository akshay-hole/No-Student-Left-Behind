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
public class StudentLongitudinalHistoryDto {
    private Long studentProfileId;
    private String rollNumber;
    private String studentName;
    private String branch;
    private Integer admissionYear;
    private Integer graduationYearExpected;
    private String currentYearCode;
    private Integer currentSemester;
    private String division;
    private String academicYear;
    private Double currentCgpa;
    private Integer totalAdvisoryPoints;
    private String academicStanding; // 'Good Standing', 'Attention Needed', 'Critical At-Risk'

    private Integer totalDegreeCredits;
    private Integer completedDegreeCredits;
    private Double overallAttendancePercentage;

    @Builder.Default
    private List<SemesterAcademicRecordDto> semesters = new ArrayList<>();

    @Builder.Default
    private List<YearSummaryDto> years = new ArrayList<>();
}
