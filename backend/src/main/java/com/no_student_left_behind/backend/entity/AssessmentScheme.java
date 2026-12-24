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
    private String academicYear;

    @Column(name = "calculation_method", length = 30)
    @Builder.Default
    private String calculationMethod = "RAW_SUM"; // 'RAW_SUM', 'WEIGHTED_PERCENTAGE', 'BEST_OF_N'

    @Column(name = "total_max_marks", nullable = false, precision = 7, scale = 2)
    @Builder.Default
    private java.math.BigDecimal totalMaxMarks = java.math.BigDecimal.ZERO;

    @Column(name = "overall_passing_percentage", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private java.math.BigDecimal overallPassingPercentage = java.math.BigDecimal.valueOf(40.00);

    @Column(name = "remediation_threshold_percentage", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private java.math.BigDecimal remediationThresholdPercentage = java.math.BigDecimal.valueOf(70.00);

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

    public List<AssessmentComponent> activeComponents() {
        return components.stream().filter(c -> Boolean.TRUE.equals(c.getIsActive()))
                .sorted(java.util.Comparator.comparing(AssessmentComponent::getSequenceOrder)
                        .thenComparing(AssessmentComponent::getComponentCode)).toList();
    }

    public AssessmentComponent requireActiveComponent(String code) {
        if (code == null || code.isBlank()) throw new IllegalArgumentException("Select an assessment component.");
        return activeComponents().stream().filter(c -> c.getComponentCode().equalsIgnoreCase(code.trim()))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Assessment component is not active for this subject."));
    }

}
