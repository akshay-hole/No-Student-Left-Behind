package com.no_student_left_behind.backend.dto;

import lombok.*;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DemoSeedResultDto {
    private boolean success;
    private String message;
    private boolean isDryRun;
    private long totalDemoStudents;
    private Map<String, Long> studentsPerAcademicYear;
    private Map<Integer, Long> studentsPerSemester;
    private long subjectEnrollmentsCount;
    private long academicRecordsCount;
    private long examMarksCount;
    private long attendanceRecordsCount;
    private long remedialAssignmentsCount;
    private long duplicateUsernamesCount;
    private long duplicateRollNumbersCount;
    private long orphanedRecordsCount;
    private long missingSemestersCount;
}

