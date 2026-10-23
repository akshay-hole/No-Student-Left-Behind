package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DepartmentAdminAssignmentResponse {
    private Long id;
    private Long userId;
    private String username;
    private String fullName;
    private Long departmentId;
    private String departmentName;
    private String departmentCode;
    private String status;
    private LocalDateTime assignedAt;
}
