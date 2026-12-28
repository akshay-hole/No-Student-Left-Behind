package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.TaskWork.*;
import com.no_student_left_behind.backend.service.TaskWorkflow;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class TaskWorkflowController {
    private final TaskWorkflow workflow;

    @PostMapping("/faculty/work")
    public Long assign(@Valid @RequestBody Create body, @AuthenticationPrincipal UserDetails user) {
        return workflow.assign(body, user);
    }

    @GetMapping("/faculty/work/unpublished")
    @PreAuthorize("hasRole('FACULTY')")
    public List<Unpublished> unpublished(@RequestParam Long subjectId, @AuthenticationPrincipal UserDetails user) {
        return workflow.unpublished(subjectId, user);
    }

    @PostMapping("/faculty/work/publish/{id}")
    @PreAuthorize("hasRole('FACULTY')")
    public int publish(@PathVariable Long id, @Valid @RequestBody Publish body, @AuthenticationPrincipal UserDetails user) {
        return workflow.publishGeneral(id, body, user);
    }

    @GetMapping("/faculty/work")
    public List<Item> board(@RequestParam Long subjectId, @AuthenticationPrincipal UserDetails user) {
        return workflow.board(subjectId, user);
    }

    @PostMapping("/faculty/work/{id}/review")
    public void review(@PathVariable Long id, @Valid @RequestBody Decision body, @AuthenticationPrincipal UserDetails user) {
        workflow.decide(id, body, user);
    }

    @GetMapping("/students/work")
    @PreAuthorize("hasRole('STUDENT')")
    public List<Item> mine(@AuthenticationPrincipal UserDetails user) {
        return workflow.mine(user.getUsername());
    }

    @PostMapping("/students/work/{id}/start")
    @PreAuthorize("hasRole('STUDENT')")
    public void start(@PathVariable Long id, @AuthenticationPrincipal UserDetails user) {
        workflow.start(id, user.getUsername());
    }

    @PostMapping("/students/work/{id}/submit")
    @PreAuthorize("hasRole('STUDENT')")
    public void submit(@PathVariable Long id, @RequestParam(required = false) String notes,
                       @RequestParam(required = false) String url, @RequestParam(required = false) MultipartFile file,
                       @AuthenticationPrincipal UserDetails user) {
        workflow.submit(id, user.getUsername(), notes, url, file);
    }

    @GetMapping("/tasks/evidence/{activityId}")
    public ResponseEntity<byte[]> evidence(@PathVariable Long activityId, @AuthenticationPrincipal UserDetails user) {
        var attachment = workflow.download(activityId, user);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(attachment.getActivity().getFilename()).build().toString())
                .body(attachment.getContent());
    }

    @PostMapping("/students/work/hand-in-exam")
    @PreAuthorize("hasRole('STUDENT')")
    public void handInExam(@RequestParam Long subjectId, @RequestParam String examType,
                           @RequestParam String notes, @AuthenticationPrincipal UserDetails user) {
        workflow.handInExam(subjectId, examType, notes, user.getUsername());
    }


    @GetMapping("/admin/task-escalations")
    public List<Escalation> escalations(@AuthenticationPrincipal UserDetails user) {
        return workflow.escalations(user);
    }

}
