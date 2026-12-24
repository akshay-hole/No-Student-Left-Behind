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
    private String category = "PRACTICE"; // 'QUIZ', 'CODING', 'READING', 'REVISION', 'EXAM_REMEDIAL', 'GENERAL_ASSIGNMENT'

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
    private String status = "PENDING"; // 'PENDING', 'SUBMITTED_FOR_REVIEW', 'COMPLETED'

    @Column(name = "exam_type", length = 50)
    private String examType; // Published assessment component code.

    @Column(name = "exam_score_percentage")
    private Double examScorePercentage;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "faculty_assignment_id")
    private FacultyAssignment facultyAssignment;

    @Column(name = "is_physically_verified")
    @Builder.Default
    private Boolean isPhysicallyVerified = false;

    @Column(name = "verified_by_faculty_name", length = 100)
    private String verifiedByFacultyName;

    @Column(name = "verification_remarks", length = 255)
    private String verificationRemarks;

    @Column(name = "student_submission_notes", columnDefinition = "TEXT")
    private String studentSubmissionNotes;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    @Column(name = "drill_key", unique = true)
    private String drillKey;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_by_faculty_id")
    private FacultyProfile assignedBy;

    private String submissionMode;
    private String taskType;

    @com.fasterxml.jackson.annotation.JsonIgnore
    private String quizAnswer;

    public boolean requiresReviewWorkflow() {
        return submissionMode != null || facultyAssignment != null || "EXAM_REMEDIAL".equals(category)
                || "GENERAL_ASSIGNMENT".equals(category) || "ASSIGNMENT".equals(category);
    }

}
