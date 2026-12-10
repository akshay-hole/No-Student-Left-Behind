package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.dto.OpportunityDto;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.CareerGuidanceRecordRepository;
import com.no_student_left_behind.backend.repository.StudentProfileRepository;
import com.no_student_left_behind.backend.service.OpportunityStudentService;
import com.no_student_left_behind.backend.service.RecommendationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class RecommendationServiceImpl implements RecommendationService {

    private final OpportunityStudentService opportunityStudentService;
    private final CareerGuidanceRecordRepository careerRepository;
    private final StudentProfileRepository profileRepository;

    /**
     * Personalised catalogue: relevance is explained from the student's recorded weak topics and
     * marks (see {@link OpportunityStudentService}); no invented match percentages.
     */
    @Override
    @Transactional(readOnly = true)
    public List<OpportunityDto> getOpportunitiesForStudent(Long studentProfileId) {
        if (studentProfileId == null) return List.of();
        return profileRepository.findById(studentProfileId)
                .map(opportunityStudentService::listForStudent)
                .orElse(List.of());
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
