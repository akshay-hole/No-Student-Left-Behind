package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.SemesterAcademicRecordDto;
import com.no_student_left_behind.backend.dto.StudentLongitudinalHistoryDto;
import com.no_student_left_behind.backend.dto.StudentTranscriptDto;

public interface StudentAcademicService {

    /**
     * Retrieves the complete 4-year longitudinal academic history (Semesters 1-8, FE-BE)
     * for the specified student, utilizing authenticated identity and institutional grading rules.
     */
    StudentLongitudinalHistoryDto getLongitudinalHistory(String username, Long studentProfileId);

    /**
     * Retrieves the student transcript for a specific semester or the active term,
     * including dynamic assessment components, attendance metrics, and verified standings.
     */
    StudentTranscriptDto getTranscript(String username, Long studentProfileId, Integer semesterNumber);

    /**
     * Retrieves a single semester's academic record and evaluated courses.
     */
    SemesterAcademicRecordDto getSemesterRecord(String username, Long studentProfileId, Integer semesterNumber);

    /**
     * Records or updates subject attendance percentage, cascading to semester attendance.
     */
    void updateSubjectAttendance(Long studentProfileId, Long subjectId, Double attendancePercentage);
}

