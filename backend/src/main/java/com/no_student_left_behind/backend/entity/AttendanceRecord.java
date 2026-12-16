package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;

/** A single student's status for one attendance session. */
@Entity
@Table(name = "attendance_records",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_attendance_record_student",
                        columnNames = {"session_id", "student_profile_id"})
        },
        indexes = {
                @Index(name = "idx_attendance_record_student", columnList = "student_profile_id")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AttendanceRecord {

    public static final String PRESENT = "PRESENT";
    public static final String ABSENT = "ABSENT";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private AttendanceSession session;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @Column(name = "status", nullable = false, length = 10)
    private String status;
}
