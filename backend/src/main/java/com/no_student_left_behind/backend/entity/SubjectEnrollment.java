package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Represents the official sovereign academic enrollment and grading for a student in a subject.
 * Faculty grades remain sovereign and are never overwritten by advisory points or AI diagnostics.
 */
@Entity
@Table(name = "subject_enrollments", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"student_profile_id", "subject_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubjectEnrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(name = "internal_marks")
    private Double internalMarks; // Official internal marks (out of 20 or 25)

    @Column(name = "mid_term_marks")
    private Double midTermMarks; // Official midterm marks (out of 30 or 50)

    @Column(name = "end_sem_marks")
    private Double endSemMarks; // End semester marks (out of 100)

    @Column(name = "total_score")
    private Double totalScore;

    @Column(name = "official_grade", length = 5)
    private String officialGrade; // e.g. "O", "A+", "A", "B+", "B", "C", "F"

    @Column(name = "attendance_percentage")
    private Double attendancePercentage;

    @Column(name = "faculty_feedback", columnDefinition = "TEXT")
    private String facultyFeedback;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
