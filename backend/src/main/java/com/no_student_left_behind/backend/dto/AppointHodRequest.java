package com.no_student_left_behind.backend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AppointHodRequest {
    @NotNull(message = "Faculty ID is required")
    private Long facultyId;

    private LocalDate startDate;
    private String remarks;

    public void setFacultyProfileId(Long facultyProfileId) {
        if (this.facultyId == null) {
            this.facultyId = facultyProfileId;
        }
    }
}
