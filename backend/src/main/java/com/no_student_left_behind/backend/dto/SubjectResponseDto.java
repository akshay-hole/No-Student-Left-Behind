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
public class SubjectResponseDto {
    private Long id;
    private String code;
    private String name;
    private String department;
    private Integer semesterNumber;
    private String yearCode;
    private Integer credits;
    private String category;
    private String status;
    private String curriculumPattern;
    private Boolean isActive;
    private List<SyllabusTopicDto> topics;
}
