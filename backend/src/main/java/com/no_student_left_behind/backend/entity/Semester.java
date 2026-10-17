package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "semesters")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Semester {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "academic_year_id", nullable = false)
    private AcademicYear academicYear;

    @Column(name = "semester_number", nullable = false, unique = true)
    private Integer semesterNumber; // 1 to 8

    @Column(name = "term_type", nullable = false, length = 10)
    private String termType; // 'ODD' or 'EVEN'
}
