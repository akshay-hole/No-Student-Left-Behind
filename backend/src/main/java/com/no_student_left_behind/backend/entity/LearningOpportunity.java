package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "learning_opportunities")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LearningOpportunity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 100)
    private String provider; // 'NPTEL', 'Microsoft', 'Google Cloud', 'Coursera', 'AWS'

    @Column(nullable = false, length = 50)
    @Builder.Default
    private String category = "CERTIFICATION"; // 'CERTIFICATION', 'INTERNSHIP', 'HACKATHON', 'RESEARCH'

    @Column(length = 100)
    private String domain; // 'Cloud & Systems', 'AI & Machine Learning', 'Database Engineering'

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "badge_text", length = 50)
    private String badgeText; // e.g. "Free Enrollment", "Official Voucher", "Govt Recognized"

    @Column(name = "external_url", length = 500)
    private String externalUrl;

    @Column(name = "deadline_date")
    private LocalDate deadlineDate;

    @Column(name = "deadline_str", length = 100)
    private String deadlineStr; // e.g. "Closes Nov 28, 2025"

    @Column(name = "advisory_points_reward", nullable = false)
    @Builder.Default
    private Integer advisoryPointsReward = 100;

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
