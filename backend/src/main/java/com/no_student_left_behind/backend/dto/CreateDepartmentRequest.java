package com.no_student_left_behind.backend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateDepartmentRequest {

    @NotBlank
    private String name;

    @NotBlank
    private String code;

    private String description;

    private String hodName;

    private Long hodFacultyId;

    private Integer intakeCapacity;
}
