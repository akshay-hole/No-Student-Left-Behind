package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.dto.OpportunityDto;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.CareerGuidanceRecordRepository;
import com.no_student_left_behind.backend.repository.LearningOpportunityRepository;
import com.no_student_left_behind.backend.repository.StudentOpportunityRecommendationRepository;
import com.no_student_left_behind.backend.repository.StudentProfileRepository;
import com.no_student_left_behind.backend.service.RecommendationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class RecommendationServiceImpl implements RecommendationService {

    private final LearningOpportunityRepository opportunityRepository;
    private final StudentOpportunityRecommendationRepository recommendationRepository;
    private final CareerGuidanceRecordRepository careerRepository;
    private final StudentProfileRepository profileRepository;

    @Override
    @Transactional(readOnly = true)
    public List<OpportunityDto> getOpportunitiesForStudent(Long studentProfileId) {
        if (studentProfileId != null) {
            List<StudentOpportunityRecommendation> recs = recommendationRepository
                    .findByStudentProfileIdOrderByMatchScoreDesc(studentProfileId);
            if (!recs.isEmpty()) {
                return recs.stream().map(r -> {
                    LearningOpportunity op = r.getOpportunity();
                    return OpportunityDto.builder()
                            .id(op.getId())
                            .title(op.getTitle())
                            .provider(op.getProvider())
                            .badge(op.getBadgeText())
                            .domain(op.getDomain())
                            .matchScore(r.getMatchScore())
                            .externalUrl(op.getExternalUrl())
                            .deadline(op.getDeadlineStr())
                            .points(op.getAdvisoryPointsReward())
                            .build();
                }).collect(Collectors.toList());
            }
        }

        return opportunityRepository.findByIsActiveTrue().stream().map(op -> OpportunityDto.builder()
                .id(op.getId())
                .title(op.getTitle())
                .provider(op.getProvider())
                .badge(op.getBadgeText())
                .domain(op.getDomain())
                .matchScore(94.0)
                .externalUrl(op.getExternalUrl())
                .deadline(op.getDeadlineStr())
                .points(op.getAdvisoryPointsReward())
                .build()).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> getCareerGuidance(Long studentProfileId) {
        StudentProfile profile = null;
        if (studentProfileId != null) {
            profile = profileRepository.findById(studentProfileId).orElse(null);
        }

        CareerGuidanceRecord record = null;
        if (profile != null) {
            record = careerRepository.findFirstByStudentProfileIdOrderByUpdatedAtDesc(profile.getId()).orElse(null);
        }

        Map<String, Object> data = new HashMap<>();
        if (record != null) {
            data.put("available", true);
            data.put("aiModelUsed", record.getAiModelUsed());
            data.put("targetRole", record.getTargetRole());
            data.put("readinessScore", record.getReadinessScore());
            data.put("primaryStrengths", record.getPrimaryStrengths());
            data.put("criticalGaps", record.getCriticalGaps());
            data.put("longitudinalSummary", record.getLongitudinalSummary());
            data.put("recommendedNextMilestone", record.getRecommendedNextMilestone());
        } else {
            // No guidance generated yet - never fabricate a profile.
            data.put("available", false);
            data.put("targetRole", null);
            data.put("readinessScore", null);
            data.put("primaryStrengths", null);
            data.put("criticalGaps", null);
            data.put("longitudinalSummary", "No career guidance has been generated for this student yet.");
            data.put("recommendedNextMilestone", null);
        }

        return data;
    }
}
