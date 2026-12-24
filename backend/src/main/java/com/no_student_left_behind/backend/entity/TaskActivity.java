package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/** One immutable entry per hand-in, review, reminder or other transition. */
@Entity
@Table(name = "task_activity_logs", indexes = @Index(columnList = "task_id"))
@Getter @Builder @NoArgsConstructor @AllArgsConstructor
public class TaskActivity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id")
    private AssignedMicroTask task;
    @Column(nullable = false)
    private String actor;
    @Column(nullable = false)
    private String action;
    @Column(columnDefinition = "TEXT")
    private String notes;
    @Column(columnDefinition = "TEXT")
    private String evidenceUrl;
    private String filename;
    @Builder.Default
    private LocalDateTime occurredAt = LocalDateTime.now();
}
