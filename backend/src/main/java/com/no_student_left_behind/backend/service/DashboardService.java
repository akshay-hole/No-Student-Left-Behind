package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.DashboardSummaryDto;

public interface DashboardService {
    DashboardSummaryDto getStudentDashboard(Long studentProfileId);
    DashboardSummaryDto getDashboardByUsername(String username);
}
