package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "task_attachments")
@Getter @NoArgsConstructor @AllArgsConstructor
public class TaskAttachment {
    @Id
    private Long activityId;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId @JoinColumn(name = "activity_id")
    private TaskActivity activity;
    @Column(nullable = false, columnDefinition = "bytea")
    private byte[] content;
}
