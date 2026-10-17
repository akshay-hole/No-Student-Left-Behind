package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "reassessment_records")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReassessmentRecord {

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
    @JoinColumn(name = "subject_id")
    private Subject subject;

    @Column(name = "pre_score", nullable = false)
    private Double preScore; // e.g. 42.0%

    @Column(name = "post_score", nullable = false)
    private Double postScore; // e.g. 84.0%

    @Column(name = "delta_improvement", nullable = false)
    private Double deltaImprovement; // e.g. +42.0%

    @Column(name = "points_earned", nullable = false)
    @Builder.Default
    private Integer pointsEarned = 75;

    @Column(length = 30)
    @Builder.Default
    private String outcome = "MASTERY_ACHIEVED"; // 'MASTERY_ACHIEVED', 'PARTIAL_IMPROVEMENT', 'RETEST_REQUIRED'

    @CreationTimestamp
    @Column(name = "assessed_at", updatable = false)
    private LocalDateTime assessedAt;
}
