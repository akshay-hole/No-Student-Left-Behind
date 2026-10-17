package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubjectSkillDto {
    private String subject;
    private Double studentScore;
    private Double departmentAverage;
    @Builder.Default
    private Double fullMark = 100.0;
}
