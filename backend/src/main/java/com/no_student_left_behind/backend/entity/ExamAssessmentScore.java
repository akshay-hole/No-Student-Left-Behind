package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "exam_assessment_scores")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamAssessmentScore {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "syllabus_topic_id", nullable = false)
    private SyllabusTopic topic;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "evaluator_faculty_id")
    private FacultyProfile evaluator;

    @Column(name = "exam_type", nullable = false, length = 50)
    private String examType; // 'UNIT_TEST_1', 'IN_SEM', 'UNIT_TEST_2', 'TERM_WORK', 'PRELIM'

    @Column(name = "max_marks", nullable = false)
    private Double maxMarks;

    @Column(name = "obtained_marks", nullable = false)
    private Double obtainedMarks;

    @Column(name = "percentage", nullable = false)
    private Double percentage;

    @Column(name = "exam_date")
    private LocalDate examDate;

    @Column(name = "academic_year", length = 20)
    @Builder.Default
    private String academicYear = "AY 2025-2026";

    @Column(name = "is_absent")
    @Builder.Default
    private Boolean isAbsent = false;

    @Column(name = "is_exempt")
    @Builder.Default
    private Boolean isExempt = false;

    @Column(name = "status", length = 20)
    @Builder.Default
    private String status = "SUBMITTED"; // 'SUBMITTED', 'ABSENT', 'EXEMPT', 'PENDING'

    @Column(name = "normalized_score")
    private Double normalizedScore;

    @Column(name = "weighted_score")
    private Double weightedScore;

    @Column(length = 255)
    private String remarks;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    public void calculatePercentage() {
        if (maxMarks != null && maxMarks > 0 && obtainedMarks != null) {
            this.percentage = Math.round(((obtainedMarks / maxMarks) * 100.0) * 10.0) / 10.0;
        }
    }
}
