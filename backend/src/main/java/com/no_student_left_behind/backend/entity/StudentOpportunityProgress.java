package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * A student's progress on one learning opportunity:
 * SAVED -> ENROLLED -> COMPLETION_SUBMITTED -> VERIFIED (points awarded) or REJECTED.
 * Advisory points are only ever awarded on staff verification, never on self-declaration.
 */
@Entity
@Table(name = "student_opportunity_progress", uniqueConstraints = {
        @UniqueConstraint(name = "uk_student_opportunity_progress", columnNames = {"student_profile_id", "learning_opportunity_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentOpportunityProgress {

    public static final String SAVED = "SAVED";
    public static final String ENROLLED = "ENROLLED";
    public static final String COMPLETION_SUBMITTED = "COMPLETION_SUBMITTED";
    public static final String VERIFIED = "VERIFIED";
    public static final String REJECTED = "REJECTED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "learning_opportunity_id", nullable = false)
    private LearningOpportunity opportunity;

    @Column(nullable = false, length = 30)
    private String status;

    /** Certificate / completion proof link supplied by the student. */
    @Column(name = "evidence_url", length = 500)
    private String evidenceUrl;

    @Column(name = "student_note", columnDefinition = "TEXT")
    private String studentNote;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "reviewer_note", columnDefinition = "TEXT")
    private String reviewerNote;

    @Column(name = "reviewed_by", length = 100)
    private String reviewedBy;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "points_awarded")
    private Integer pointsAwarded;

    /** Optimistic lock: two reviewers can never both verify (and award points for) one claim. */
    @Version
    private Long version;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
