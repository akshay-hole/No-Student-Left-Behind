package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserResponse {
    private Long id;
    private String name;
    private String firstName;
    private String lastName;
    private String email;
    private String phoneNumber;
    private String role;
    private java.util.List<String> roles;
    private String department;
    private String identifier;
    private String designation;
    private Integer currentSemester;
    private String currentYearCode;
    private String status;
    private String registeredDate;
    private String username;
}
