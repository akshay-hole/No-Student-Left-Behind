package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SystemAuditLogResponse {
    private String id;
    private String timestamp;
    private String action;
    private String performedBy;
    private String targetResource;
    private String departmentName;
    private String ipAddress;
    private String details;
    private String severity;
}
