package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiDiagnosticResponse {
    private String rootCauseCategory;
    private String rootCauseSummary;
    private String prerequisiteSubject;
    private String severity;
    private String recommendedAction;
    private String aiModelUsed;
}

