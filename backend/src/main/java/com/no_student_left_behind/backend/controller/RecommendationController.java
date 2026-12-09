package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.OpportunityDto;
import com.no_student_left_behind.backend.entity.StudentProfile;
import com.no_student_left_behind.backend.security.StudentSecurityService;
import com.no_student_left_behind.backend.service.RecommendationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/recommendations")
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationService recommendationService;
    private final StudentSecurityService studentSecurityService;

    @GetMapping("/opportunities")
    public ResponseEntity<List<OpportunityDto>> getOpportunities(
            @RequestParam(required = false) Long studentProfileId,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(recommendationService.getOpportunitiesForStudent(
                resolveProfileId(userDetails, studentProfileId)));
    }

    @GetMapping("/career")
    public ResponseEntity<Map<String, Object>> getCareerGuidance(
            @RequestParam(required = false) Long studentProfileId,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(recommendationService.getCareerGuidance(
                resolveProfileId(userDetails, studentProfileId)));
    }

    /** Students are pinned to their own profile; staff may pass any profile id (or none). */
    private Long resolveProfileId(UserDetails userDetails, Long requestedStudentProfileId) {
        StudentProfile profile = studentSecurityService.resolveStudentProfile(userDetails, requestedStudentProfileId);
        return profile != null ? profile.getId() : null;
    }
}
