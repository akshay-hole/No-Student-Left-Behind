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
    private Double standardPassingPercentage = 40.0;
    private Integer remedialPhysicalVerificationPoints = 100;
    private Integer reassessmentPassPoints = 50;
    private Integer microTaskCompletionPoints = 25;
    private Integer defaultRemedialDueDays = 5;
    private Integer defaultQuizDueDays = 3;
    private Integer remedialQuestionsCount = 10;
}

