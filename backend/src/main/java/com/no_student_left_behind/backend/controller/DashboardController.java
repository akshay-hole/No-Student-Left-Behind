package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.DashboardSummaryDto;
import com.no_student_left_behind.backend.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/summary")
    public ResponseEntity<DashboardSummaryDto> getDashboardSummary(
            @RequestParam(required = false) Long studentProfileId,
            @AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails != null && studentProfileId == null) {
            return ResponseEntity.ok(dashboardService.getDashboardByUsername(userDetails.getUsername()));
        }
        return ResponseEntity.ok(dashboardService.getStudentDashboard(studentProfileId));
    }
}
