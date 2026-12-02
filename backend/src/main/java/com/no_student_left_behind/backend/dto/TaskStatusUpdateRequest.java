package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskStatusUpdateRequest {
    private String status; // 'PENDING', 'IN_PROGRESS', 'COMPLETED'
    private Boolean completed;

    public String getResolvedStatus() {
        if (status != null && !status.isBlank()) {
            return status.toUpperCase();
        }
        if (completed != null) {
            return completed ? "COMPLETED" : "PENDING";
        }
        return "PENDING";
    }
}
