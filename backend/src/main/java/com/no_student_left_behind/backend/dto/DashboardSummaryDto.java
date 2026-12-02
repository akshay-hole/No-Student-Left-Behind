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
public class DashboardSummaryDto {
    private String studentName;
    private String rollNumber;
    private String department;
    private String yearCode;
    private String academicYearLabel;
    private String currentDateBadge;
    private Integer currentSemester;
    private String division;
    private Integer admissionYear;
    private Integer graduationYearExpected;
    private String academicYear;

    private Integer totalSubjects;
    private Integer masteredTopics;
    private Integer totalTopics;
    private Integer pendingTasksCount;
    private Integer totalAdvisoryPoints;
    private Integer pointsTarget;
    private Double pointsProgressPercentage;

    private List<SubjectSkillDto> radarSkills;
    private List<ImprovementAreaDto> improvementAreas;
    private List<TaskDto> upcomingTasks;
    private List<OpportunityDto> opportunities;
    private List<ActivityDto> recentActivities;
}
