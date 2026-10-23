package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "assessment_components")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssessmentComponent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "scheme_id", nullable = false)
    private AssessmentScheme scheme;

    @Column(name = "component_code", nullable = false, length = 50)
    private String componentCode; // 'UNIT_TEST_1', 'IN_SEM', 'PRACTICAL', 'ORAL_VIVA', 'TERM_WORK'

    @Column(name = "display_name", nullable = false, length = 150)
    private String displayName; // e.g. 'Oral / Viva Voce Examination'

    @Column(nullable = false, length = 40)
    @Builder.Default
    private String category = "THEORY_INTERNAL"; // 'THEORY_INTERNAL', 'PRACTICAL_VIVA', 'TERM_WORK', 'SUMMATIVE'

    @Column(name = "max_raw_marks", nullable = false, precision = 7, scale = 2)
    @Builder.Default
    private java.math.BigDecimal maxRawMarks = java.math.BigDecimal.valueOf(25.00);

    @Column(name = "weightage_percent", nullable = false, precision = 7, scale = 2)
    @Builder.Default
    private java.math.BigDecimal weightagePercent = java.math.BigDecimal.valueOf(20.00);

    @Column(name = "passing_marks", nullable = false, precision = 7, scale = 2)
    @Builder.Default
    private java.math.BigDecimal passingMarks = java.math.BigDecimal.valueOf(10.00);

    @Column(name = "is_mandatory", nullable = false)
    @Builder.Default
    private Boolean isMandatory = true;

    @Column(name = "sequence_order", nullable = false)
    @Builder.Default
    private Integer sequenceOrder = 1;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
