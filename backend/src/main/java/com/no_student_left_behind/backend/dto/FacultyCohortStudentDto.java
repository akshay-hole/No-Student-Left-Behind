package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FacultyCohortStudentDto {
    private Long id;
    private String name;
    private String rollNumber;
    private String email;
    private String department;
    private String currentYearCode;
    private Integer currentSemester;
    private String division;
    private Double currentCgpa;
    private Integer advisoryPoints;
    private String riskLevel; // 'High', 'Moderate', 'Low'
    private String status; // 'Active' | 'Inactive'
    private String username;
}
