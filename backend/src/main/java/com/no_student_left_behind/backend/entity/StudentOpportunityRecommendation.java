package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "student_opportunity_recommendations", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"student_profile_id", "learning_opportunity_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentOpportunityRecommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "learning_opportunity_id", nullable = false)
    private LearningOpportunity opportunity;

    @Column(name = "match_score", nullable = false)
    private Double matchScore; // e.g. 94.5%

    @Column(name = "match_rationale", columnDefinition = "TEXT")
    private String matchRationale;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "RECOMMENDED"; // 'RECOMMENDED', 'SAVED', 'APPLIED', 'COMPLETED'

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
