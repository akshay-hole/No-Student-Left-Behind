package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.*;
import com.no_student_left_behind.backend.service.AssessmentSchemeService;
import com.no_student_left_behind.backend.service.CatalogScopeService;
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
public class AssessmentSchemeController {

    private final AssessmentSchemeService assessmentSchemeService;
    private final CatalogScopeService catalogScopeService;

    // Reads are limited to the caller's departments (see CatalogScopeService), the same way the
    // writes below are checked against DepartmentScopeService.

    @GetMapping("/schemes/published")
    public ResponseEntity<AssessmentSchemeResponse> getPublishedSchemeForSubject(
            @RequestParam Long subjectId,
            @AuthenticationPrincipal UserDetails caller
    ) {
        catalogScopeService.requireSubject(catalogScopeService.viewFor(caller), subjectId);
        return ResponseEntity.ok(assessmentSchemeService.getPublishedSchemeForSubject(subjectId));
    }

    @GetMapping("/schemes")
    public ResponseEntity<List<AssessmentSchemeResponse>> getSchemes(
            @RequestParam(required = false) Long subjectId,
            @AuthenticationPrincipal UserDetails caller
    ) {
        CatalogScopeService.View view = catalogScopeService.viewFor(caller);
        if (subjectId != null) {
            catalogScopeService.requireSubject(view, subjectId);
            return ResponseEntity.ok(assessmentSchemeService.getSchemesBySubject(subjectId));
        }
        return ResponseEntity.ok(catalogScopeService.filterListed(view, assessmentSchemeService.getAllSchemes(),
                AssessmentSchemeResponse::getSubjectId, AssessmentSchemeResponse::getDepartment));
    }

    @GetMapping("/schemes/{id}")
    public ResponseEntity<AssessmentSchemeResponse> getSchemeById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails caller
    ) {
        AssessmentSchemeResponse scheme = assessmentSchemeService.getSchemeById(id);
        catalogScopeService.requireOpen(catalogScopeService.viewFor(caller), scheme.getSubjectId(), scheme.getDepartment());
        return ResponseEntity.ok(scheme);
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
