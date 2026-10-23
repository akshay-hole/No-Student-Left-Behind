package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.*;

import java.util.List;

public interface AssessmentSchemeService {
    AssessmentSchemeResponse getPublishedSchemeForSubject(Long subjectId);
    List<AssessmentSchemeResponse> getAllSchemes();
    List<AssessmentSchemeResponse> getSchemesBySubject(Long subjectId);
    AssessmentSchemeResponse getSchemeById(Long schemeId);
    AssessmentSchemeResponse createScheme(CreateAssessmentSchemeRequest request, String currentUsername);
    AssessmentSchemeResponse publishScheme(Long schemeId, String currentUsername);
    AssessmentSchemeResponse archiveScheme(Long schemeId, String currentUsername);
    AssessmentComponentResponse addComponent(Long schemeId, CreateAssessmentComponentRequest request, String currentUsername);
    AssessmentComponentResponse updateComponent(Long componentId, UpdateAssessmentComponentRequest request, String currentUsername);
    void deleteComponent(Long componentId, String currentUsername);
}
