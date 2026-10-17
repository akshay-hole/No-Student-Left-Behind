package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.entity.DiagnosticQuestion;
import com.no_student_left_behind.backend.entity.DiagnosticQuiz;
import com.no_student_left_behind.backend.service.AssessmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/assessments")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AssessmentController {

    private final AssessmentService assessmentService;

    @GetMapping("/quizzes")
    public ResponseEntity<List<DiagnosticQuiz>> getQuizzes(@RequestParam(required = false) String yearCode) {
        return ResponseEntity.ok(assessmentService.getAvailableQuizzes(yearCode));
    }

    @GetMapping("/quizzes/{quizId}/questions")
    public ResponseEntity<List<DiagnosticQuestion>> getQuizQuestions(@PathVariable Long quizId) {
        return ResponseEntity.ok(assessmentService.getQuizQuestions(quizId));
    }

    @PostMapping("/quizzes/{quizId}/submit")
    public ResponseEntity<Map<String, Object>> submitQuiz(
            @PathVariable Long quizId,
            @RequestParam(defaultValue = "1") Long studentProfileId,
            @RequestBody Map<Long, String> answers) {
        return ResponseEntity.ok(assessmentService.submitDiagnosticQuiz(quizId, studentProfileId, answers));
    }

    @PostMapping("/reassess")
    public ResponseEntity<Map<String, Object>> submitReassessment(
            @RequestParam(defaultValue = "1") Long studentProfileId,
            @RequestParam(defaultValue = "1") Long topicId,
            @RequestParam Double preScore,
            @RequestParam Double postScore) {
        return ResponseEntity.ok(assessmentService.submitReassessment(studentProfileId, topicId, preScore, postScore));
    }
}
