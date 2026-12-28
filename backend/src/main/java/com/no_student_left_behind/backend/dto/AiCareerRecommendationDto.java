package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiCareerRecommendationDto {
    private String roleTitle;
    private Integer matchPercentage;
    private String rationale;
    private List<String> verifiedStrengths;
    private List<String> skillGaps;
    private List<String> recommendedElectives;
    private String aiModelUsed;
    private boolean insufficientData;
}

