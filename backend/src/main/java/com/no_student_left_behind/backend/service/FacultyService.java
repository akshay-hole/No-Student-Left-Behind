package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.AdminUserResponse;
import com.no_student_left_behind.backend.dto.FacultyCohortStudentDto;
import com.no_student_left_behind.backend.dto.RegisterRequest;

import java.util.List;

public interface FacultyService {
    List<FacultyCohortStudentDto> getCohortStudents(String facultyUsername);
    AdminUserResponse enrollStudent(RegisterRequest request, String facultyUsername);
}
