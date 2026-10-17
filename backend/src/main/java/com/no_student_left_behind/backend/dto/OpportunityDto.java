package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OpportunityDto {
    private Long id;
    private String title;
    private String provider;
    private String badge;
    private String domain;
    private Double matchScore;
    private String externalUrl;
    private String deadline;
    private Integer points;
}
