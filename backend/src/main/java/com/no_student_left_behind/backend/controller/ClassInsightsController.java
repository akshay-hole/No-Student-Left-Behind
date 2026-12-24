package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.service.AiService;
import com.no_student_left_behind.backend.service.ClassInsights;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/faculty/class-insights")
@RequiredArgsConstructor
public class ClassInsightsController {
    private final ClassInsights insights;
    private final AiService ai;

    @GetMapping
    public ClassInsights.Report report(@RequestParam Long subjectId, @AuthenticationPrincipal UserDetails user) {
        return insights.report(subjectId, null, user);
    }

    @PostMapping("/draft")
    public AiService.PracticeDraft draft(@RequestParam Long subjectId, @RequestParam Long studentId,
                                         @RequestParam Long topicId, @AuthenticationPrincipal UserDetails user) {
        var report = insights.report(subjectId, studentId, user);
        var gap = report.students().get(0).gaps().stream().filter(t -> topicId.equals(t.id())).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Refresh insights and choose a current weak topic."));
        return ai.draftPractice(report.subject(), gap.title(), gap.latest(), gap.consecutiveLows(), report.target());
    }
}
