package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * One lecture / practical / tutorial for which attendance was taken.
 * A class (subject + division) can have at most one session per date and lecture slot.
 */
@Entity
@Table(name = "attendance_sessions",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_attendance_session_slot",
                        columnNames = {"subject_id", "division", "session_date", "lecture_slot"})
        },
        indexes = {
                @Index(name = "idx_attendance_session_class", columnList = "subject_id, division, session_date")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AttendanceSession {

    public static final String MODE_MARK_ABSENT = "MARK_ABSENT";
    public static final String MODE_MARK_PRESENT = "MARK_PRESENT";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    /** Faculty member who took attendance; null when recorded by an administrator. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "faculty_profile_id")
    private FacultyProfile facultyProfile;

    /** Normalised division, e.g. "A", or "ALL" for a whole-subject class. */
    @Column(name = "division", nullable = false, length = 20)
    private String division;

    @Column(name = "session_date", nullable = false)
    private LocalDate sessionDate;

    /** Lecture number within the day (1 = first lecture). */
    @Column(name = "lecture_slot", nullable = false)
    private Integer lectureSlot;

    @Column(name = "session_type", nullable = false, length = 20)
    @Builder.Default
    private String sessionType = "LECTURE"; // LECTURE, PRACTICAL, TUTORIAL

    @Column(name = "topic_covered", length = 255)
    private String topicCovered;

    /** How the faculty member marked the register: ticked absentees or ticked presentees. */
    @Column(name = "marking_mode", nullable = false, length = 20)
    private String markingMode;

    @Column(name = "total_students", nullable = false)
    private Integer totalStudents;

    @Column(name = "present_count", nullable = false)
    private Integer presentCount;

    @Column(name = "recorded_by", nullable = false, length = 100)
    private String recordedBy;

    @Column(name = "last_edited_by", length = 100)
    private String lastEditedBy;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
