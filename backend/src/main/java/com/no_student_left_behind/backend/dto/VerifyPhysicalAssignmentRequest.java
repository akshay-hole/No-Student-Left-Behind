package com.no_student_left_behind.backend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VerifyPhysicalAssignmentRequest {
    @NotNull(message = "Task ID is required")
    private Long taskId;
    private String remarks;
}
