package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "student_profiles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", unique = true, nullable = false)
    private User user;

    @Column(name = "roll_number", unique = true, nullable = false, length = 50)
    private String rollNumber;

    @Column(nullable = false, length = 100)
    private String branch; // e.g. 'Computer Engineering' / 'AI & Data Science'

    @Column(name = "current_year_code", nullable = false, length = 10)
    private String currentYearCode; // 'FE', 'SE', 'TE', 'BE'

    @Column(name = "current_semester", nullable = false)
    private Integer currentSemester; // 1 to 8

    @Column(nullable = false, length = 10)
    @Builder.Default
    private String division = "A";

    @Column(name = "admission_year", nullable = false)
    private Integer admissionYear;

    @Column(name = "graduation_year_expected", nullable = false)
    private Integer graduationYearExpected;

    @Column(name = "total_advisory_points", nullable = false)
    @Builder.Default
    private Integer totalAdvisoryPoints = 0;

    @Column(name = "current_cgpa")
    private Double currentCgpa;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
