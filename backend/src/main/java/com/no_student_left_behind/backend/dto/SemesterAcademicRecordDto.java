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
public class SemesterAcademicRecordDto {
    private Integer semesterNumber;
    private String yearCode; // 'FE', 'SE', 'TE', 'BE'
    private String academicYearName; // 'First Year', 'Second Year', etc.
    private String academicSession; // e.g. '2023 - 2024'
    private String termType; // 'ODD', 'EVEN'
    private String status; // 'CLEARED', 'ATKT', 'IN_PROGRESS', 'UPCOMING'
    private Double sgpa;
    private Double cumulativeCgpa;
    private Double attendancePercentage;
    private Boolean hasAttendanceDeficit; // true if attendance < 75.0%
    private Integer totalCredits;
    private Integer earnedCredits;
    private Integer coursesCount;
    private Integer clearedCoursesCount;
    private String remarks;
    @Builder.Default
    private List<String> events = new ArrayList<>();
    @Builder.Default
    private List<StudentCourseMarksDto> courses = new ArrayList<>();
}

