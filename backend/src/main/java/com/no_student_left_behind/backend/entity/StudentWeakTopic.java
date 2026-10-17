package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "student_weak_topics")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentWeakTopic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "syllabus_topic_id", nullable = false)
    private SyllabusTopic topic;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(name = "mastery_score", nullable = false)
    private Double masteryScore; // e.g. 42.0 (representing 42%)

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String severity = "HIGH"; // 'HIGH', 'MEDIUM', 'LOW'

    @Column(name = "root_cause_summary", columnDefinition = "TEXT")
    private String rootCauseSummary; // e.g. "Root cause: Dynamic memory allocation and pointer offsets from SE"

    @Column(name = "is_resolved", nullable = false)
    @Builder.Default
    private Boolean isResolved = false;

    @Column(name = "identified_date")
    private LocalDate identifiedDate;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
