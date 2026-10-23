package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.*;
import com.no_student_left_behind.backend.service.AssessmentSchemeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/assessments")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AssessmentSchemeController {

    private final AssessmentSchemeService assessmentSchemeService;

    @GetMapping("/schemes/published")
    public ResponseEntity<AssessmentSchemeResponse> getPublishedSchemeForSubject(
            @RequestParam Long subjectId
    ) {
        return ResponseEntity.ok(assessmentSchemeService.getPublishedSchemeForSubject(subjectId));
    }

    @GetMapping("/schemes")
    public ResponseEntity<List<AssessmentSchemeResponse>> getSchemes(
            @RequestParam(required = false) Long subjectId
    ) {
        if (subjectId != null) {
            return ResponseEntity.ok(assessmentSchemeService.getSchemesBySubject(subjectId));
        }
        return ResponseEntity.ok(assessmentSchemeService.getAllSchemes());
    }

    @GetMapping("/schemes/{id}")
    public ResponseEntity<AssessmentSchemeResponse> getSchemeById(@PathVariable Long id) {
        return ResponseEntity.ok(assessmentSchemeService.getSchemeById(id));
    }

    @PostMapping("/schemes")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<AssessmentSchemeResponse> createScheme(
            @Valid @RequestBody CreateAssessmentSchemeRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        String username = userDetails != null ? userDetails.getUsername() : "admin";
        return ResponseEntity.ok(assessmentSchemeService.createScheme(request, username));
    }

    @PostMapping("/schemes/{id}/publish")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<AssessmentSchemeResponse> publishScheme(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        String username = userDetails != null ? userDetails.getUsername() : "admin";
        return ResponseEntity.ok(assessmentSchemeService.publishScheme(id, username));
    }

    @PostMapping("/schemes/{id}/archive")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<AssessmentSchemeResponse> archiveScheme(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        String username = userDetails != null ? userDetails.getUsername() : "admin";
        return ResponseEntity.ok(assessmentSchemeService.archiveScheme(id, username));
    }

    @PostMapping("/schemes/{schemeId}/components")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<AssessmentComponentResponse> addComponent(
            @PathVariable Long schemeId,
            @Valid @RequestBody CreateAssessmentComponentRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        String username = userDetails != null ? userDetails.getUsername() : "admin";
        return ResponseEntity.ok(assessmentSchemeService.addComponent(schemeId, request, username));
    }

    @PutMapping("/components/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<AssessmentComponentResponse> updateComponent(
            @PathVariable Long id,
            @RequestBody UpdateAssessmentComponentRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        String username = userDetails != null ? userDetails.getUsername() : "admin";
        return ResponseEntity.ok(assessmentSchemeService.updateComponent(id, request, username));
    }

    @DeleteMapping("/components/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<Void> deleteComponent(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        String username = userDetails != null ? userDetails.getUsername() : "admin";
        assessmentSchemeService.deleteComponent(id, username);
        return ResponseEntity.noContent().build();
    }
}
