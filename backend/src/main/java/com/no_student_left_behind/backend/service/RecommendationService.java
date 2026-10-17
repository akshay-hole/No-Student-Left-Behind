package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.OpportunityDto;

import java.util.List;
import java.util.Map;

public interface RecommendationService {
    List<OpportunityDto> getOpportunitiesForStudent(Long studentProfileId);
    Map<String, Object> getCareerGuidance(Long studentProfileId);
}
