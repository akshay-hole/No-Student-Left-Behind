package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "assigned_micro_tasks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssignedMicroTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id")
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "syllabus_topic_id")
    private SyllabusTopic topic;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(length = 50)
    @Builder.Default
    private String category = "PRACTICE"; // 'QUIZ', 'CODING', 'READING', 'REVISION'

    @Column(length = 20)
    @Builder.Default
    private String priority = "MEDIUM"; // 'HIGH', 'MEDIUM', 'LOW'

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "due_time_str", length = 50)
    private String dueTimeStr; // e.g. "Today, 5:00 PM"

    @Column(name = "points_reward", nullable = false)
    @Builder.Default
    private Integer pointsReward = 50;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "PENDING"; // 'PENDING', 'IN_PROGRESS', 'COMPLETED'

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
