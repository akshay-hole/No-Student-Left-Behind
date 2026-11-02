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
public class AiQuizQuestionDto {
    private Integer id;
    private String question;
    private List<String> options;
    private Integer correctIndex;
    private String explanation;
    private String difficulty;
}

