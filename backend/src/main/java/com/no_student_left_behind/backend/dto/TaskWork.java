package com.no_student_left_behind.backend.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class TaskWork {
    private TaskWork() {}

    public record Create(@NotNull Long studentId, @NotNull Long subjectId, Long topicId,
                         @NotBlank @Size(max = 180) String title,
                         @NotBlank @Size(max = 4000) String instructions,
                         @NotBlank @Size(max = 80) String type,
                         @NotBlank @Pattern(regexp = "LOW|MEDIUM|HIGH") String priority,
                         @NotNull @FutureOrPresent LocalDate dueDate,
                         @NotNull @Min(0) @Max(1000) Integer points,
                         @NotBlank @Pattern(regexp = "FILE|LINK|PHYSICAL|DEMO|CERTIFICATE|QUIZ") String mode,
                         @Size(max = 255) String answer) {}

    public record Publish(@NotNull @FutureOrPresent LocalDate dueDate,
                          @NotBlank @Pattern(regexp = "FILE|LINK|PHYSICAL") String mode) {}

    public record Unpublished(Long id, String title, String instructions, List<String> questions,
                              LocalDate dueDate, int points) {}

    public record Decision(@NotBlank @Pattern(regexp = "BEGIN_REVIEW|APPROVE|RETURN|REMIND|ESCALATE") String action,
                           @Size(max = 255) String feedback, Long submissionId) {}

    public record Event(Long id, String actor, String action, String notes,
                        String url, String filename, LocalDateTime at) {}

    public record Item(Long id, Long studentId, String student, String rollNumber, String subject, String topic,
                       String title, String instructions, String type, String mode, String priority,
                       LocalDate dueDate, int points, String assignedBy, String status, boolean overdue,
                       LocalDateTime createdAt, LocalDateTime submittedAt, LocalDateTime completedAt,
                       String verifiedBy, String feedback, List<Event> history,
                       Long assignmentId, String category, List<String> questions) {}

    public record Escalation(Long taskId, String title, String student, String rollNumber, String department,
                             String subject, String teacher, String reason, LocalDate dueDate, LocalDateTime at) {}

}
