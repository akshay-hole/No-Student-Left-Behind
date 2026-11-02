package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.AiCareerRecommendationDto;
import com.no_student_left_behind.backend.dto.AiDiagnosticResponse;
import com.no_student_left_behind.backend.dto.AiQuizQuestionDto;
import com.no_student_left_behind.backend.dto.AiStudyGuideResponse;
import com.no_student_left_behind.backend.dto.StudentTranscriptDto;
import com.no_student_left_behind.backend.service.AiService;
import com.no_student_left_behind.backend.service.TeachingAllocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AiController {

    private final AiService aiService;
    private final TeachingAllocationService teachingAllocationService;

    @GetMapping("/diagnose")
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

    @GetMapping("/quiz")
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
        String username = userDetails != null ? userDetails.getUsername() : null;
        if (username == null) {
            try {
                org.springframework.security.core.Authentication auth =
                        org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
                if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
                    username = auth.getName();
                }
            } catch (Exception ignored) {}
        }

        StudentTranscriptDto transcript = teachingAllocationService.getStudentTranscript(username, studentProfileId);
        return ResponseEntity.ok(aiService.generateCareerRecommendation(transcript, refresh));
    }
}

