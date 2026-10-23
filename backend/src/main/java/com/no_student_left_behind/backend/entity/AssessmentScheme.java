package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "assessment_schemes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssessmentScheme {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(name = "scheme_name", nullable = false, length = 150)
    private String schemeName;

    @Column(name = "academic_year", length = 20)
    @Builder.Default
    private String academicYear = "AY 2025-2026";

    @Column(name = "calculation_method", length = 30)
    @Builder.Default
    private String calculationMethod = "RAW_SUM"; // 'RAW_SUM', 'WEIGHTED_PERCENTAGE', 'BEST_OF_N'

    @Column(name = "total_max_marks", nullable = false, precision = 7, scale = 2)
    @Builder.Default
    private java.math.BigDecimal totalMaxMarks = java.math.BigDecimal.valueOf(100.00);

    @Column(name = "overall_passing_percentage", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private java.math.BigDecimal overallPassingPercentage = java.math.BigDecimal.valueOf(40.00);

    @Column(name = "remediation_threshold_percentage", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private java.math.BigDecimal remediationThresholdPercentage = java.math.BigDecimal.valueOf(50.00);

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String status = "PUBLISHED"; // 'DRAFT', 'PUBLISHED', 'ARCHIVED'

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_user_id")
    private User createdBy;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @OneToMany(mappedBy = "scheme", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<AssessmentComponent> components = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
