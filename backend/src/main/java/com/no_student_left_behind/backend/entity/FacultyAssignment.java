package com.no_student_left_behind.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "faculty_assignments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class FacultyAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "subject_id", nullable = false)
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler", "syllabusTopics"})
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "faculty_profile_id")
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    private FacultyProfile facultyProfile;

    /**
     * 'TEST_LINKED' (associated with a specific exam like UT1, IN_SEM) or 'GENERAL'
     */
    @Column(name = "assignment_type", nullable = false, length = 50)
    @Builder.Default
    private String assignmentType = "TEST_LINKED";

    /**
     * If TEST_LINKED: 'UNIT_TEST_1', 'IN_SEM', 'UNIT_TEST_2', 'PRELIM', etc.
     */
    @Column(name = "exam_type", length = 50)
    private String examType;

    @Column(columnDefinition = "TEXT")
    private String description;

    /**
     * Stores the 10 questions (or problem statements) as a formatted JSON or structured text
     */
    @Column(name = "questions_json", columnDefinition = "TEXT")
    private String questionsJson;

    @Column(name = "total_questions", nullable = false)
    @Builder.Default
    private Integer totalQuestions = 10;

    @Column(name = "points_reward", nullable = false)
    @Builder.Default
    private Integer pointsReward = 100;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "due_time_str", length = 50)
    @Builder.Default
    private String dueTimeStr = "Within 5 days";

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
