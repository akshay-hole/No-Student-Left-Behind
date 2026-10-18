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
@CrossOrigin(origins = "*")
public class SubjectController {

    private final SubjectService subjectService;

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

    @GetMapping("/{id}/topics")
    public ResponseEntity<List<SyllabusTopicDto>> getSubjectTopics(@PathVariable Long id) {
        return ResponseEntity.ok(subjectService.getSubjectTopics(id));
    }

    @PostMapping
    public ResponseEntity<SubjectResponseDto> createSubject(@Valid @RequestBody CreateSubjectRequest request) {
        return ResponseEntity.ok(subjectService.createSubject(request));
    }
}
