package com.no_student_left_behind.backend.dto;

import jakarta.validation.constraints.*;

public record FacultyRoleRequest(@NotNull Long departmentId,
                                 @NotBlank @Size(max = 50) String employeeCode,
                                 @NotBlank @Size(max = 100) String designation) {}
