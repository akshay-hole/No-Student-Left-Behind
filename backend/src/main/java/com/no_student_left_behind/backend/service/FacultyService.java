package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.AdminUserResponse;
import com.no_student_left_behind.backend.dto.FacultyCohortStudentDto;
import com.no_student_left_behind.backend.dto.RegisterRequest;

import java.util.List;

public interface FacultyService {
    /**
     * A faculty member's cohort: students of their own department (exact name match) plus students
     * enrolled in subjects they are allocated to. Empty when the user has no faculty profile.
     */
    List<FacultyCohortStudentDto> getCohortStudents(String facultyUsername);

    /** Every student, for administrators (callers narrow it for department admins). */
    List<FacultyCohortStudentDto> getAllCohortStudents();

    AdminUserResponse enrollStudent(RegisterRequest request, String facultyUsername);
}
