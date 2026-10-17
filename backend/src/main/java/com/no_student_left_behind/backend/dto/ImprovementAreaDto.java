package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImprovementAreaDto {
    private Long id;
    private String title;
    private String subject;
    private Double score;
    private String severity;
    private String rootCause;
    private String prerequisiteTopic;
    private Boolean isResolved;
}
