package com.no_student_left_behind.backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "app.institutional-policy")
@Getter
@Setter
public class InstitutionalPolicyProperties {
    private Double gapRemediationThresholdPercentage = 70.0;
    private Double attendanceDeficitThresholdPercentage = 75.0;
    /** Hours after recording during which faculty may correct a lecture's attendance. */
    private Integer attendanceEditWindowHours = 48;
    /** How many days back faculty may record a missed lecture (admins are not limited). */
    private Integer attendanceBackdateDays = 7;
    private Integer maxLectureSlotsPerDay = 10;
    /** Time zone used to decide what "today" is for attendance. */
    private String institutionTimezone = "Asia/Kolkata";
    private Double standardPassingPercentage = 40.0;
    private Integer remedialPhysicalVerificationPoints = 100;
    private Integer reassessmentPassPoints = 50;
    private Integer microTaskCompletionPoints = 25;
    private Integer defaultRemedialDueDays = 5;
    private Integer defaultQuizDueDays = 3;
    private Integer remedialQuestionsCount = 10;
}

