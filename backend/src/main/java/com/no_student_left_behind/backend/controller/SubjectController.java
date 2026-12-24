package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.CreateSubjectRequest;
import com.no_student_left_behind.backend.dto.SubjectResponseDto;
import com.no_student_left_behind.backend.dto.SyllabusTopicDto;
import com.no_student_left_behind.backend.service.CatalogScopeService;
import com.no_student_left_behind.backend.service.SubjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/subjects")
@RequiredArgsConstructor
public class SubjectController {

    private final SubjectService subjectService;
    private final com.no_student_left_behind.backend.service.DepartmentScopeService departmentScopeService;
    private final CatalogScopeService catalogScopeService;

    /**
     * Subjects the caller may see: everything for ADMIN, only their own departments for a
     * department admin (a Computer Engineering admin never gets Information Technology subjects),
     * own department plus allocated subjects for faculty, own branch for students.
     */
    @GetMapping
    public ResponseEntity<List<SubjectResponseDto>> getAllSubjects(
            @RequestParam(required = false) Integer semesterNumber,
            @RequestParam(required = false) String department,
            @AuthenticationPrincipal UserDetails caller
    ) {
        CatalogScopeService.View view = catalogScopeService.viewFor(caller);
        boolean byDepartment = department != null && !department.isBlank();
        List<SubjectResponseDto> subjects;
        if (semesterNumber != null) {
            subjects = subjectService.getSubjectsBySemester(semesterNumber);
            if (byDepartment) {
                String wanted = CatalogScopeService.normalize(department);
                subjects = subjects.stream()
                        .filter(s -> wanted.equals(CatalogScopeService.normalize(s.getDepartment())))
                        .toList();
            }
        } else if (byDepartment) {
            subjects = subjectService.getSubjectsByDepartment(department.trim());
        } else {
            subjects = subjectService.getAllSubjects();
        }
        return ResponseEntity.ok(catalogScopeService.filterListed(
                view, subjects, SubjectResponseDto::getId, SubjectResponseDto::getDepartment));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SubjectResponseDto> getSubjectById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails caller
    ) {
        SubjectResponseDto subject = subjectService.getSubjectById(id);
        catalogScopeService.requireOpen(catalogScopeService.viewFor(caller), subject.getId(), subject.getDepartment());
        return ResponseEntity.ok(subject);
    }

    @GetMapping("/{id}/topics")
    public ResponseEntity<List<SyllabusTopicDto>> getSubjectTopics(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails caller
    ) {
        SubjectResponseDto subject = subjectService.getSubjectById(id);
        catalogScopeService.requireOpen(catalogScopeService.viewFor(caller), subject.getId(), subject.getDepartment());
        return ResponseEntity.ok(subjectService.getSubjectTopics(id));
    }

    @PostMapping
    @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<SubjectResponseDto> createSubject(
            @Valid @RequestBody CreateSubjectRequest request,
            java.security.Principal principal
    ) {
        if (principal != null) {
            departmentScopeService.validateAccess(principal.getName(), request.getDepartment());
        }
        return ResponseEntity.ok(subjectService.createSubject(request));
    }

    @PutMapping("/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<SubjectResponseDto> updateSubject(
            @PathVariable Long id,
            @RequestBody com.no_student_left_behind.backend.dto.UpdateSubjectRequest request,
            java.security.Principal principal
    ) {
        if (principal != null) {
            SubjectResponseDto existing = subjectService.getSubjectById(id);
            departmentScopeService.validateAccess(principal.getName(), existing.getDepartment());
        }
        return ResponseEntity.ok(subjectService.updateSubject(id, request));
    }

    @DeleteMapping("/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<Void> archiveSubject(@PathVariable Long id, java.security.Principal principal) {
        if (principal != null) {
            SubjectResponseDto existing = subjectService.getSubjectById(id);
            departmentScopeService.validateAccess(principal.getName(), existing.getDepartment());
        }
        subjectService.archiveSubject(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/restore")
    @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<SubjectResponseDto> restoreSubject(@PathVariable Long id, java.security.Principal principal) {
        if (principal != null) {
            SubjectResponseDto existing = subjectService.getSubjectById(id);
            departmentScopeService.validateAccess(principal.getName(), existing.getDepartment());
        }
        return ResponseEntity.ok(subjectService.restoreSubject(id));
    }
}
