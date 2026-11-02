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
public class AiStudyGuideResponse {
    private String topicName;
    private String subjectName;
    private Integer estimatedMinutes;
    private String intuition;
    private List<String> keyConcepts;
    private String codeOrVisualExample;
    private List<String> commonPitfalls;
    private String summary;
    private String aiModelUsed;
}

