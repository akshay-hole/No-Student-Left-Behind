package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "syllabus_topics")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SyllabusTopic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(name = "unit_number", nullable = false)
    private Integer unitNumber;

    @Column(nullable = false, length = 200)
    private String title; // e.g. 'Virtual Memory & Page Replacement', 'Relational Normalization'

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "prerequisite_topic_id")
    private SyllabusTopic prerequisiteTopic; // Connects SE Pointers to TE Memory!

    @Column(name = "difficulty_level", length = 20)
    @Builder.Default
    private String difficultyLevel = "MEDIUM"; // 'BASIC', 'MEDIUM', 'ADVANCED'

    @Column(columnDefinition = "TEXT")
    private String description; // Learning outcomes and topics breakdown

    @Column(name = "planned_hours")
    @Builder.Default
    private Integer plannedHours = 8;

    @Column(name = "version_tag", length = 30)
    @Builder.Default
    private String versionTag = "v1";

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    public String getTopicName() {
        return this.title;
    }
}
