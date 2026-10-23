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
public class UpdateSubjectRequest {
    private String name;
    private String code;
    private Integer credits;
    private String category;
    private String status;
    private String curriculumPattern;
    private List<String> topicTitles;
}
