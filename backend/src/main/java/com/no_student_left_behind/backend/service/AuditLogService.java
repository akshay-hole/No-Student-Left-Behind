package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.SystemAuditLogResponse;

import java.util.List;

public interface AuditLogService {
    void record(String action, String targetResource, String departmentName, String details, String severity, String actingUsername);
    List<SystemAuditLogResponse> getAuditLogs(String actingUsername);
}
