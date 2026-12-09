package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.AiCareerRecommendationDto;
import com.no_student_left_behind.backend.dto.AiDiagnosticResponse;
import com.no_student_left_behind.backend.dto.AiQuizQuestionDto;
import com.no_student_left_behind.backend.dto.AiStudyGuideResponse;
import com.no_student_left_behind.backend.dto.StudentTranscriptDto;
import com.no_student_left_behind.backend.entity.StudentProfile;
import com.no_student_left_behind.backend.security.StudentSecurityService;
import com.no_student_left_behind.backend.service.AiService;
import com.no_student_left_behind.backend.service.TeachingAllocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiService aiService;
    private final TeachingAllocationService teachingAllocationService;
    private final StudentSecurityService studentSecurityService;

    /** Free-text prompt endpoint: staff only, to limit prompt abuse and AI quota burn. */
    @GetMapping("/diagnose")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<AiDiagnosticResponse> diagnoseRootCause(
            @RequestParam(required = false, defaultValue = "Computer Engineering") String subjectName,
            @RequestParam(required = false, defaultValue = "Core Algorithms") String topicName,
            @RequestParam(required = false, defaultValue = "Incorrect choice") String wrongAnswer,
            @RequestParam(required = false, defaultValue = "Concept evaluation") String question
    ) {
        return ResponseEntity.ok(aiService.diagnoseRootCause(subjectName, topicName, wrongAnswer, question));
    }

    @GetMapping("/study-guide")
    public ResponseEntity<AiStudyGuideResponse> getStudyGuide(
            @RequestParam(required = false, defaultValue = "Computer Engineering") String subjectName,
            @RequestParam(required = false, defaultValue = "Core Algorithms") String topicName
    ) {
        return ResponseEntity.ok(aiService.generateStudyGuide(subjectName, topicName));
    }

    /** Returns answer keys, so students must not call it directly; students get quizzes via assessments. */
    @GetMapping("/quiz")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<List<AiQuizQuestionDto>> generateQuiz(
            @RequestParam(required = false, defaultValue = "Computer Engineering") String subjectName,
            @RequestParam(required = false, defaultValue = "Core Algorithms") String topicName,
            @RequestParam(defaultValue = "3") int count
    ) {
        return ResponseEntity.ok(aiService.generateQuizQuestions(subjectName, topicName, count));
    }

    @GetMapping("/career-guidance")
    public ResponseEntity<AiCareerRecommendationDto> getCareerGuidance(
            @RequestParam(required = false) Long studentProfileId,
            @RequestParam(defaultValue = "false") boolean refresh,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        StudentProfile profile = studentSecurityService.resolveStudentProfile(userDetails, studentProfileId);
        if (profile == null) {
            throw new IllegalArgumentException("Student profile required.");
        }
        String studentUsername = profile.getUser() != null ? profile.getUser().getUsername() : null;
        StudentTranscriptDto transcript = teachingAllocationService.getStudentTranscript(studentUsername, profile.getId());
        return ResponseEntity.ok(aiService.generateCareerRecommendation(transcript, refresh));
    }
}
