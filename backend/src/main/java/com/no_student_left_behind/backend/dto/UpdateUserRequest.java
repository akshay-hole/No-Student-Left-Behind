package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateUserRequest {
    private String firstName;
    private String lastName;
    private String email;
    private String phoneNumber;

    // Student-specific fields
    private String rollNumber;
    private String branch;
    private Integer currentSemester;
    private String currentYearCode;

    // Faculty-specific fields
    private String employeeCode;
    private String designation;
    private String department;
}
