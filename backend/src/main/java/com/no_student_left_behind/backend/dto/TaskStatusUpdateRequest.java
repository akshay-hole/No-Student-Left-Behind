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
public class TaskStatusUpdateRequest {
    @NotBlank
    private String status; // 'PENDING', 'IN_PROGRESS', 'COMPLETED'
}
