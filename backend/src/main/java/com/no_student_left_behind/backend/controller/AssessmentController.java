package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.entity.DiagnosticQuestion;
import com.no_student_left_behind.backend.entity.DiagnosticQuiz;
import com.no_student_left_behind.backend.entity.StudentProfile;
import com.no_student_left_behind.backend.security.StudentSecurityService;
import com.no_student_left_behind.backend.service.AssessmentService;
import com.no_student_left_behind.backend.service.ReassessmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/assessments")
@RequiredArgsConstructor
public class AssessmentController {

    private final AssessmentService assessmentService;
    private final StudentSecurityService studentSecurityService;
    private final ReassessmentService reassessmentService;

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

    /**
     * Issues a server-scored re-assessment for one of the student's weak topics, or for a subject.
     * Questions are returned without answers; the answers stay on the server.
     */
    @PostMapping("/reassessments/start")
    public ResponseEntity<Map<String, Object>> startReassessment(
            @RequestParam(required = false) Long weakTopicId,
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) String subjectName,
            @AuthenticationPrincipal UserDetails userDetails) {
        StudentProfile profile = requireOwnStudentProfile(userDetails);
        return ResponseEntity.ok(reassessmentService.startReassessment(profile.getId(), weakTopicId, subjectId, subjectName));
    }

    /** Scores an issued attempt once. Body: { "questionId": selectedOptionIndex, ... }. */
    @PostMapping("/reassessments/{attemptId}/submit")
    public ResponseEntity<Map<String, Object>> submitReassessment(
            @PathVariable Long attemptId,
            @RequestBody Map<Long, Integer> answers,
            @AuthenticationPrincipal UserDetails userDetails) {
        StudentProfile profile = requireOwnStudentProfile(userDetails);
        return ResponseEntity.ok(reassessmentService.submitReassessment(attemptId, profile.getId(), answers));
    }

    @GetMapping("/reassessments/overview")
    public ResponseEntity<Map<String, Object>> getReassessmentOverview(
            @RequestParam(required = false) Long studentProfileId,
            @AuthenticationPrincipal UserDetails userDetails) {
        StudentProfile profile = studentSecurityService.resolveStudentProfile(userDetails, studentProfileId);
        if (profile == null) {
            throw new IllegalArgumentException("Student profile required.");
        }
        return ResponseEntity.ok(reassessmentService.getOverview(profile.getId()));
    }

    /** Re-assessments are taken by the student themself; staff cannot take one on a student's behalf. */
    private StudentProfile requireOwnStudentProfile(UserDetails userDetails) {
        StudentProfile profile = studentSecurityService.resolveStudentProfile(userDetails, null);
        if (profile == null) {
            throw new AccessDeniedException("Only students can take re-assessments.");
        }
        return profile;
    }
}
