package com.no_student_left_behind.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssignSubjectRequest {
    @NotBlank(message = "Faculty username is required")
    private String facultyUsername;

    @NotNull(message = "Subject ID is required")
    private Long subjectId;

    @NotBlank @Size(max = 20)
    private String division;

    @NotBlank @Size(max = 20)
    private String academicYear;
}
