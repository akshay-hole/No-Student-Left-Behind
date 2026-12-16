package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "career_guidance_records")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CareerGuidanceRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @Column(name = "target_role", nullable = false, length = 150)
    private String targetRole; // e.g. "Systems Software Engineer & Cloud Architect"

    @Column(name = "readiness_score", nullable = false)
    private Double readinessScore; // e.g. 72.5%

    @Column(name = "primary_strengths", columnDefinition = "TEXT")
    private String primaryStrengths; // e.g. "Problem Solving, Data Structures, Operating Systems Concepts"

    @Column(name = "critical_gaps", columnDefinition = "TEXT")
    private String criticalGaps; // e.g. "Computer Networks Sockets, Advanced DBMS Query Optimization"

    @Column(name = "longitudinal_summary", columnDefinition = "TEXT")
    private String longitudinalSummary;

    @Column(name = "recommended_next_milestone", columnDefinition = "TEXT")
    private String recommendedNextMilestone;

    /** Full AI recommendation payload (JSON) so cached guidance survives restarts. */
    @Column(name = "recommendation_json", columnDefinition = "TEXT")
    private String recommendationJson;

    /**
     * SHA-256 of the academic inputs the guidance was generated from. When marks change the
     * fingerprint changes and fresh guidance is generated instead of serving a stale cache.
     */
    @Column(name = "transcript_fingerprint", length = 64)
    private String transcriptFingerprint;

    @Column(name = "ai_model_used", length = 100)
    private String aiModelUsed;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
