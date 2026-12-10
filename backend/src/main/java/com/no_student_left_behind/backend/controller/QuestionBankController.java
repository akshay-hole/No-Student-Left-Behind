package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.QuestionBankRequest;
import com.no_student_left_behind.backend.service.QuestionBankService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Question bank for diagnostic tests and remedial re-assessments. Staff only: responses include answers. */
@RestController
@RequestMapping("/api/v1/question-bank")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('FACULTY', 'ADMIN', 'DEPT_ADMIN')")
public class QuestionBankController {

    private final QuestionBankService questionBankService;

    @GetMapping("/subjects")
    public ResponseEntity<List<Map<String, Object>>> subjects(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(questionBankService.listSubjects(userDetails));
    }

    @GetMapping("/subjects/{subjectId}")
    public ResponseEntity<Map<String, Object>> bank(@PathVariable Long subjectId,
                                                    @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(questionBankService.getBank(userDetails, subjectId));
    }

    @PostMapping("/subjects/{subjectId}/questions")
    public ResponseEntity<Map<String, Object>> create(@PathVariable Long subjectId,
                                                      @RequestBody QuestionBankRequest request,
                                                      @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(questionBankService.create(userDetails, subjectId, request));
    }

    @PutMapping("/questions/{questionId}")
    public ResponseEntity<Map<String, Object>> update(@PathVariable Long questionId,
                                                      @RequestBody QuestionBankRequest request,
                                                      @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(questionBankService.update(userDetails, questionId, request));
    }

    @PostMapping("/questions/{questionId}/archive")
    public ResponseEntity<Map<String, Object>> archive(@PathVariable Long questionId,
                                                       @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(questionBankService.setActive(userDetails, questionId, false));
    }

    @PostMapping("/questions/{questionId}/restore")
    public ResponseEntity<Map<String, Object>> restore(@PathVariable Long questionId,
                                                       @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(questionBankService.setActive(userDetails, questionId, true));
    }

    /** Body: {"csv": "...", "dryRun": true}. A dry run only validates; a real run is all-or-nothing. */
    @PostMapping("/subjects/{subjectId}/import")
    public ResponseEntity<Map<String, Object>> importCsv(@PathVariable Long subjectId,
                                                         @RequestBody Map<String, Object> body,
                                                         @AuthenticationPrincipal UserDetails userDetails) {
        Object csv = body.get("csv");
        boolean dryRun = !Boolean.FALSE.equals(body.get("dryRun"));
        return ResponseEntity.ok(questionBankService.importCsv(userDetails, subjectId,
                csv instanceof String s ? s : null, dryRun));
    }
}
