package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.OpportunityDto;
import com.no_student_left_behind.backend.service.RecommendationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/recommendations")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class RecommendationController {

    private final RecommendationService recommendationService;

    @GetMapping("/opportunities")
    public ResponseEntity<List<OpportunityDto>> getOpportunities(@RequestParam(required = false) Long studentProfileId) {
        return ResponseEntity.ok(recommendationService.getOpportunitiesForStudent(studentProfileId));
    }

    @GetMapping("/career")
    public ResponseEntity<Map<String, Object>> getCareerGuidance(@RequestParam(required = false) Long studentProfileId) {
        return ResponseEntity.ok(recommendationService.getCareerGuidance(studentProfileId));
    }
}
