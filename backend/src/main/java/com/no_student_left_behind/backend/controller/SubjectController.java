package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.CreateSubjectRequest;
import com.no_student_left_behind.backend.dto.SubjectResponseDto;
import com.no_student_left_behind.backend.dto.SyllabusTopicDto;
import com.no_student_left_behind.backend.service.SubjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/subjects")
@RequiredArgsConstructor
public class SubjectController {

    private final SubjectService subjectService;
    private final com.no_student_left_behind.backend.service.DepartmentScopeService departmentScopeService;

    @GetMapping
    public ResponseEntity<List<SubjectResponseDto>> getAllSubjects(
            @RequestParam(required = false) Integer semesterNumber,
            @RequestParam(required = false) String department
    ) {
        if (semesterNumber != null) {
            return ResponseEntity.ok(subjectService.getSubjectsBySemester(semesterNumber));
        }
        if (department != null && !department.isBlank()) {
            return ResponseEntity.ok(subjectService.getSubjectsByDepartment(department));
        }
        return ResponseEntity.ok(subjectService.getAllSubjects());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SubjectResponseDto> getSubjectById(@PathVariable Long id) {
        return ResponseEntity.ok(subjectService.getSubjectById(id));
    }

    @GetMapping("/{id}/topics")
    public ResponseEntity<List<SyllabusTopicDto>> getSubjectTopics(@PathVariable Long id) {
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
