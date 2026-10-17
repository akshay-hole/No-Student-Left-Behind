package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Immutable ledger of all advisory performance points awarded to students.
 * Runs in parallel with official faculty grades and powers motivation & AI recommendations.
 */
@Entity
@Table(name = "advisory_points_ledger")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdvisoryPointsLedger {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @Column(name = "points_delta", nullable = false)
    private Integer pointsDelta; // e.g. +50, +75, +100

    @Column(name = "running_balance", nullable = false)
    private Integer runningBalance;

    @Column(name = "activity_type", nullable = false, length = 50)
    private String activityType; // 'MICRO_TASK_COMPLETION', 'REASSESSMENT_IMPROVEMENT', 'DIAGNOSTIC_ATTEMPT', 'OPPORTUNITY_ENROLL'

    @Column(name = "reference_id", length = 100)
    private String referenceId; // e.g. "TASK-12", "REASSESS-4"

    @Column(nullable = false, length = 255)
    private String description;

    @CreationTimestamp
    @Column(name = "recorded_at", updatable = false)
    private LocalDateTime recordedAt;
}
