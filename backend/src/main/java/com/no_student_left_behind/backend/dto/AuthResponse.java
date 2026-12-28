package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {
    private String token;
    @Builder.Default
    private String type = "Bearer";
    private Long userId;
    private String username;
    private String email;
    private String fullName;
    private List<String> roles;
    private Long studentProfileId;
    private String rollNumber;
    private String department;
    private String facultyDepartment;
    private String employeeCode;
    private String designation;
    private String currentYearCode;
    private Integer currentSemester;
    private String division;
    private Integer admissionYear;
    private String academicYear;
    /** True when the user must replace a password chosen by an administrator. */
    private boolean passwordChangeRequired;
}
