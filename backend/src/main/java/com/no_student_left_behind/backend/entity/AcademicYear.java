package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "academic_years")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AcademicYear {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 10)
    private String code; // 'FE', 'SE', 'TE', 'BE'

    @Column(nullable = false, length = 50)
    private String name; // 'First Year', 'Second Year', 'Third Year', 'Final Year'
}
