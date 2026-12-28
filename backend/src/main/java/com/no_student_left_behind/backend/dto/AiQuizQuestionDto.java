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
    /** Where the question came from: AI, FACULTY_BANK or BUILT_IN_BANK. */
    private String source;
    private String aiModelUsed;

    public static final String SOURCE_AI = "AI";
    public static final String SOURCE_FACULTY_BANK = "FACULTY_BANK";
    public static final String SOURCE_BUILT_IN_BANK = "BUILT_IN_BANK";
}

