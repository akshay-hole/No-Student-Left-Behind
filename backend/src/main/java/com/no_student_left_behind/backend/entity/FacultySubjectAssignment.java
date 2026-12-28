package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "faculty_subject_assignments", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"faculty_profile_id", "subject_id", "academic_year", "division"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FacultySubjectAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "faculty_profile_id", nullable = false)
    private FacultyProfile facultyProfile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(name = "academic_year", nullable = false, length = 20)
    @Builder.Default
    private String academicYear = "AY 2025-2026";

    @Column(name = "division", nullable = false, length = 20)
    @Builder.Default
    private String division = "Div A";

    @Column(name = "is_primary_instructor", nullable = false)
    @Builder.Default
    private Boolean isPrimaryInstructor = true;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public static boolean coversDivision(String allocated, String student) {
        String scope = normalizeDivision(allocated);
        return "ALL".equals(scope) || scope.equals(normalizeDivision(student));
    }

    public static String normalizeDivision(String division) {
        if (division == null || division.isBlank()) return "ALL";
        String d = division.trim().toUpperCase(java.util.Locale.ROOT).replaceFirst("^DIV(ISION)?\\.?\\s*", "").trim();
        return d.isEmpty() ? "ALL" : d;
    }
}
