package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "subjects")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Subject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "semester_id", nullable = false)
    private Semester semester;

    @Column(nullable = false, unique = true, length = 50)
    private String code; // e.g. 'CS301', 'AIDS301'

    @Column(nullable = false, length = 150)
    private String name; // e.g. 'Operating Systems', 'Database Management Systems'

    @Column(nullable = false, length = 100)
    private String department;

    @Column(nullable = false)
    @Builder.Default
    private Integer credits = 4;

    @Column(length = 30)
    @Builder.Default
    private String category = "THEORY"; // 'THEORY', 'PRACTICAL', 'INTEGRATED', 'PROJECT'

    @Column(length = 20)
    @Builder.Default
    private String status = "PUBLISHED"; // 'DRAFT', 'PUBLISHED', 'ARCHIVED'

    @Column(name = "curriculum_pattern", length = 50)
    @Builder.Default
    private String curriculumPattern = "Autonomous 2024";

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    public String getSubjectName() {
        return this.name;
    }

    public String getSubjectCode() {
        return this.code;
    }
}
