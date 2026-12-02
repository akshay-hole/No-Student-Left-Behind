package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.entity.DiagnosticQuestion;
import com.no_student_left_behind.backend.entity.DiagnosticQuiz;
import com.no_student_left_behind.backend.entity.StudentProfile;
import com.no_student_left_behind.backend.security.StudentSecurityService;
import com.no_student_left_behind.backend.service.AssessmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/assessments")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AssessmentController {

    private final AssessmentService assessmentService;
    private final StudentSecurityService studentSecurityService;

    @GetMapping("/quizzes")
    public ResponseEntity<List<Map<String, Object>>> getQuizzes(@RequestParam(required = false) String yearCode) {
        return ResponseEntity.ok(assessmentService.getAvailableQuizzesDto(yearCode));
    }

    @GetMapping("/quizzes/{quizId}/questions")
    public ResponseEntity<List<Map<String, Object>>> getQuizQuestions(@PathVariable Long quizId) {
        return ResponseEntity.ok(assessmentService.getQuizQuestionsDto(quizId));
    }

    @PostMapping("/quizzes/{quizId}/submit")
    public ResponseEntity<Map<String, Object>> submitQuiz(
            @PathVariable Long quizId,
            @RequestParam(required = false) Long studentProfileId,
            @RequestBody Map<Long, String> answers,
            @AuthenticationPrincipal UserDetails userDetails) {
        StudentProfile profile = studentSecurityService.resolveStudentProfile(userDetails, studentProfileId);
        if (profile == null) {
            throw new IllegalArgumentException("Student profile required.");
        }
        return ResponseEntity.ok(assessmentService.submitDiagnosticQuiz(quizId, profile.getId(), answers));
    }

    @GetMapping("/remedial-questions")
    public ResponseEntity<List<Map<String, Object>>> getRemedialQuestions(
            @RequestParam(required = false) Long topicId,
            @RequestParam(required = false) String topicTitle) {
        return ResponseEntity.ok(assessmentService.getRemedialQuestionsForTopic(topicId, topicTitle));
    }

    @GetMapping("/subject-remedial-questions")
    public ResponseEntity<List<Map<String, Object>>> getSubjectRemedialQuestions(
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) String subjectName) {
        return ResponseEntity.ok(assessmentService.getRemedialQuestionsForSubject(subjectId, subjectName));
    }

    @PostMapping("/reassess")
    public ResponseEntity<Map<String, Object>> submitReassessment(
            @RequestParam(required = false) Long studentProfileId,
            @RequestParam(defaultValue = "1") Long topicId,
            @RequestParam Double preScore,
            @RequestParam Double postScore,
            @AuthenticationPrincipal UserDetails userDetails) {
        StudentProfile profile = studentSecurityService.resolveStudentProfile(userDetails, studentProfileId);
        if (profile == null) {
            throw new IllegalArgumentException("Student profile required.");
        }
        return ResponseEntity.ok(assessmentService.submitReassessment(profile.getId(), topicId, preScore, postScore));
    }
}
