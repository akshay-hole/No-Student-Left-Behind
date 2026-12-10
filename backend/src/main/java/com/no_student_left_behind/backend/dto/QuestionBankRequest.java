package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** One multiple-choice question as entered by faculty (form or CSV row). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuestionBankRequest {
    /** Syllabus topic of the subject this question tests. */
    private Long topicId;
    private String questionText;
    private String optionA;
    private String optionB;
    private String optionC;
    private String optionD;
    /** "A", "B", "C" or "D". */
    private String correctOption;
    private String explanation;
    /** EASY, MEDIUM or HARD (defaults to MEDIUM). */
    private String difficulty;
}
