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
            data.put("targetRole", record.getTargetRole());
            data.put("readinessScore", record.getReadinessScore());
            data.put("primaryStrengths", record.getPrimaryStrengths());
            data.put("criticalGaps", record.getCriticalGaps());
            data.put("longitudinalSummary", record.getLongitudinalSummary());
            data.put("recommendedNextMilestone", record.getRecommendedNextMilestone());
        } else {
            data.put("targetRole", "Systems Software Engineer & Cloud Architect");
            data.put("readinessScore", 72.5);
            data.put("primaryStrengths", "Data Structures & Algorithms, Operating Systems Concepts, Problem Solving");
            data.put("criticalGaps", "Computer Networks Socket Programming, Advanced DBMS Indexing");
            data.put("longitudinalSummary", "Consistent progress from FE Engineering Mechanics through SE Data Structures. Currently excelling in Third Year (TE) core systems engineering.");
            data.put("recommendedNextMilestone", "Complete NPTEL Advanced Operating Systems certification and complete Virtual Memory micro-tasks.");
        }

        return data;
    }
}
