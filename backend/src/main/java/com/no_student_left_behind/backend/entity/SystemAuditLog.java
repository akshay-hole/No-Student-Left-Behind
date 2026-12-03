package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "audit_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SystemAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String action;

    @Column(name = "performed_by", nullable = false, length = 150)
    private String performedBy;

    @Column(name = "target_resource", nullable = false, length = 255)
    private String targetResource;

    @Column(name = "department_name", length = 150)
    private String departmentName;

    @Column(name = "ip_address", length = 64)
    private String ipAddress;

    @Column(length = 1000)
    private String details;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String severity = "Info";

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.severity == null || this.severity.isBlank()) {
            this.severity = "Info";
        }
    }
}
