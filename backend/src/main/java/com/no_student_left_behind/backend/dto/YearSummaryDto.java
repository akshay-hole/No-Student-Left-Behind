package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class YearSummaryDto {
    private String yearCode; // 'FE', 'SE', 'TE', 'BE'
    private String yearTitle; // 'First Year (FE)'
    private String period; // '2023 - 2024'
    private String sgpa; // '8.00', 'In Progress', 'Upcoming'
    private String status; // 'Completed', 'In Progress (Active Term)', 'Scheduled'
    private String notes;
    @Builder.Default
    private List<String> events = new ArrayList<>();
    @Builder.Default
    private List<Integer> semesterNumbers = new ArrayList<>();
}

