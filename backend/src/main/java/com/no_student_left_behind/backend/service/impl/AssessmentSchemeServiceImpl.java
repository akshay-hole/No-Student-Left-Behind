package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.dto.*;
import com.no_student_left_behind.backend.entity.AssessmentComponent;
import com.no_student_left_behind.backend.entity.AssessmentScheme;
import com.no_student_left_behind.backend.entity.Subject;
import com.no_student_left_behind.backend.entity.User;
import com.no_student_left_behind.backend.repository.AssessmentComponentRepository;
import com.no_student_left_behind.backend.repository.AssessmentSchemeRepository;
import com.no_student_left_behind.backend.repository.SubjectRepository;
import com.no_student_left_behind.backend.repository.UserRepository;
import com.no_student_left_behind.backend.service.AssessmentSchemeService;
import com.no_student_left_behind.backend.service.AuditLogService;
import com.no_student_left_behind.backend.service.DepartmentScopeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AssessmentSchemeServiceImpl implements AssessmentSchemeService {

    private final AssessmentSchemeRepository assessmentSchemeRepository;
    private final AssessmentComponentRepository assessmentComponentRepository;
    private final SubjectRepository subjectRepository;
    private final UserRepository userRepository;
    private final DepartmentScopeService departmentScopeService;
    private final AuditLogService auditLogService;

    @Override
    @Transactional(readOnly = true)
    public AssessmentSchemeResponse getPublishedSchemeForSubject(Long subjectId) {
        AssessmentScheme scheme = assessmentSchemeRepository.requirePublished(subjectId);
        return mapToResponse(scheme);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AssessmentSchemeResponse> getAllSchemes() {
        return assessmentSchemeRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AssessmentSchemeResponse> getSchemesBySubject(Long subjectId) {
        return assessmentSchemeRepository.findBySubjectId(subjectId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public AssessmentSchemeResponse getSchemeById(Long schemeId) {
        AssessmentScheme scheme = assessmentSchemeRepository.findById(schemeId)
                .orElseThrow(() -> new IllegalArgumentException("Assessment scheme not found with ID: " + schemeId));
        return mapToResponse(scheme);
    }

    @Override
    @Transactional
    public AssessmentSchemeResponse createScheme(CreateAssessmentSchemeRequest request, String currentUsername) {
        Subject subject = subjectRepository.findById(request.getSubjectId())
                .orElseThrow(() -> new IllegalArgumentException("Subject not found with ID: " + request.getSubjectId()));

        departmentScopeService.validateAccess(currentUsername, subject.getDepartment());

        User creator = userRepository.findByUsername(currentUsername).orElse(null);

        String initialStatus = request.getStatus() != null && !request.getStatus().isBlank() 
                ? request.getStatus().trim().toUpperCase() 
                : "PUBLISHED";

        AssessmentScheme scheme = AssessmentScheme.builder()
                .subject(subject)
                .schemeName(request.getSchemeName().trim())
                .academicYear(request.getAcademicYear().trim())
                .calculationMethod(request.getCalculationMethod() != null ? request.getCalculationMethod().trim() : "RAW_SUM")
                .totalMaxMarks(java.math.BigDecimal.ZERO)
                .overallPassingPercentage(request.getOverallPassingPercentage())
                .remediationThresholdPercentage(request.getRemediationThresholdPercentage())
                .status(initialStatus)
                .createdBy(creator)
                .publishedAt("PUBLISHED".equals(initialStatus) ? LocalDateTime.now() : null)
                .build();

        AssessmentScheme saved = assessmentSchemeRepository.save(scheme);

        auditLogService.record(
                "SCHEME_CREATED",
                "Scheme: " + saved.getSchemeName() + " (" + subject.getCode() + ")",
                subject.getDepartment(),
                "Created assessment scheme (" + saved.getStatus() + ") for " + subject.getCode() + " - " + subject.getName() + ".",
                "Info",
                currentUsername
        );

        return mapToResponse(saved);
    }


    @Override
    @Transactional
    public AssessmentSchemeResponse publishScheme(Long schemeId, String currentUsername) {
        AssessmentScheme scheme = assessmentSchemeRepository.findById(schemeId)
                .orElseThrow(() -> new IllegalArgumentException("Assessment scheme not found with ID: " + schemeId));

        departmentScopeService.validateAccess(currentUsername, scheme.getSubject().getDepartment());

        if ("WEIGHTED_PERCENTAGE".equalsIgnoreCase(scheme.getCalculationMethod())) {
            List<AssessmentComponent> components = assessmentComponentRepository.findBySchemeIdOrderBySequenceOrderAsc(schemeId);
            java.math.BigDecimal totalWeight = components.stream()
                    .filter(c -> Boolean.TRUE.equals(c.getIsActive()))
                    .map(AssessmentComponent::getWeightagePercent)
                    .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
            if (totalWeight.compareTo(java.math.BigDecimal.valueOf(100.00)) != 0 && totalWeight.compareTo(java.math.BigDecimal.valueOf(100)) != 0) {
                throw new IllegalArgumentException("Total active component weightage must sum to 100% for WEIGHTED_PERCENTAGE schemes. Current sum: " + totalWeight + "%");
            }
        }

        scheme.setStatus("PUBLISHED");
        scheme.setPublishedAt(LocalDateTime.now());
        AssessmentScheme saved = assessmentSchemeRepository.save(scheme);
        auditLogService.record(
                "SCHEME_PUBLISHED",
                "Scheme: " + saved.getSchemeName() + " (" + saved.getSubject().getCode() + ")",
                saved.getSubject().getDepartment(),
                "Published assessment scheme for " + saved.getSubject().getCode() + ".",
                "Info",
                currentUsername
        );
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public AssessmentSchemeResponse archiveScheme(Long schemeId, String currentUsername) {
        AssessmentScheme scheme = assessmentSchemeRepository.findById(schemeId)
                .orElseThrow(() -> new IllegalArgumentException("Assessment scheme not found with ID: " + schemeId));

        departmentScopeService.validateAccess(currentUsername, scheme.getSubject().getDepartment());

        scheme.setStatus("ARCHIVED");
        AssessmentScheme saved = assessmentSchemeRepository.save(scheme);
        auditLogService.record(
                "SCHEME_ARCHIVED",
                "Scheme: " + saved.getSchemeName() + " (" + saved.getSubject().getCode() + ")",
                saved.getSubject().getDepartment(),
                "Archived assessment scheme for " + saved.getSubject().getCode() + ".",
                "Warning",
                currentUsername
        );
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public AssessmentComponentResponse addComponent(Long schemeId, CreateAssessmentComponentRequest request, String currentUsername) {
        AssessmentScheme scheme = assessmentSchemeRepository.findById(schemeId)
                .orElseThrow(() -> new IllegalArgumentException("Assessment scheme not found with ID: " + schemeId));

        departmentScopeService.validateAccess(currentUsername, scheme.getSubject().getDepartment());

        if (request.getMaxRawMarks() != null && request.getMaxRawMarks().compareTo(java.math.BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Maximum marks must be greater than zero.");
        }
        if (request.getPassingMarks() != null && request.getMaxRawMarks() != null) {
            if (request.getPassingMarks().compareTo(request.getMaxRawMarks()) > 0) {
                throw new IllegalArgumentException("Passing marks (" + request.getPassingMarks() + ") cannot exceed maximum marks (" + request.getMaxRawMarks() + ").");
            }
        }
        if (request.getWeightagePercent() != null && (request.getWeightagePercent().compareTo(java.math.BigDecimal.ZERO) < 0 || request.getWeightagePercent().compareTo(java.math.BigDecimal.valueOf(100)) > 0)) {
            throw new IllegalArgumentException("Weightage percentage must be between 0 and 100.");
        }

        List<AssessmentComponent> existing = assessmentComponentRepository.findBySchemeIdOrderBySequenceOrderAsc(schemeId);
        if (existing.stream().anyMatch(c -> c.getComponentCode().equalsIgnoreCase(request.getComponentCode().trim()))) {
            throw new IllegalArgumentException("Component code already exists in this scheme.");
        }
        int nextSeq = existing.size() + 1;

        AssessmentComponent component = AssessmentComponent.builder()
                .scheme(scheme)
                .componentCode(request.getComponentCode().trim().toUpperCase(java.util.Locale.ROOT))
                .displayName(request.getDisplayName().trim())
                .category(request.getCategory() != null ? request.getCategory().trim().toUpperCase() : "THEORY_INTERNAL")
                .maxRawMarks(request.getMaxRawMarks())
                .weightagePercent(request.getWeightagePercent())
                .passingMarks(request.getPassingMarks())
                .isMandatory(request.getIsMandatory() != null ? request.getIsMandatory() : true)
                .sequenceOrder(nextSeq)
                .isActive(true)
                .build();

        AssessmentComponent saved = assessmentComponentRepository.save(component);
        refreshTotal(scheme);
        auditLogService.record(
                "COMPONENT_ADDED",
                "Component: " + saved.getDisplayName() + " (" + scheme.getSubject().getCode() + ")",
                scheme.getSubject().getDepartment(),
                "Added exam component " + saved.getComponentCode() + " (Max: " + saved.getMaxRawMarks() + ", Weight: " + saved.getWeightagePercent() + "%).",
                "Info",
                currentUsername
        );
        return mapComponentToResponse(saved);
    }

    @Override
    @Transactional
    public AssessmentComponentResponse updateComponent(Long componentId, UpdateAssessmentComponentRequest request, String currentUsername) {
        AssessmentComponent component = assessmentComponentRepository.findById(componentId)
                .orElseThrow(() -> new IllegalArgumentException("Assessment component not found with ID: " + componentId));

        departmentScopeService.validateAccess(currentUsername, component.getScheme().getSubject().getDepartment());

        java.math.BigDecimal effectiveMax = request.getMaxRawMarks() != null ? request.getMaxRawMarks() : component.getMaxRawMarks();
        java.math.BigDecimal effectivePassing = request.getPassingMarks() != null ? request.getPassingMarks() : component.getPassingMarks();
        if (effectiveMax.signum() <= 0 || effectivePassing.signum() < 0) {
            throw new IllegalArgumentException("Maximum marks must be positive and passing marks cannot be negative.");
        }
        if (effectivePassing != null && effectiveMax != null && effectivePassing.compareTo(effectiveMax) > 0) {
            throw new IllegalArgumentException("Passing marks (" + effectivePassing + ") cannot exceed maximum marks (" + effectiveMax + ").");
        }
        if (request.getWeightagePercent() != null && (request.getWeightagePercent().compareTo(java.math.BigDecimal.ZERO) < 0 || request.getWeightagePercent().compareTo(java.math.BigDecimal.valueOf(100)) > 0)) {
            throw new IllegalArgumentException("Weightage percentage must be between 0 and 100.");
        }

        if (request.getDisplayName() != null && !request.getDisplayName().isBlank()) {
            component.setDisplayName(request.getDisplayName().trim());
        }
        if (request.getCategory() != null && !request.getCategory().isBlank()) {
            component.setCategory(request.getCategory().trim().toUpperCase());
        }
        if (request.getMaxRawMarks() != null) {
            component.setMaxRawMarks(request.getMaxRawMarks());
        }
        if (request.getWeightagePercent() != null) {
            component.setWeightagePercent(request.getWeightagePercent());
        }
        if (request.getPassingMarks() != null) {
            component.setPassingMarks(request.getPassingMarks());
        }
        if (request.getIsMandatory() != null) {
            component.setIsMandatory(request.getIsMandatory());
        }
        if (request.getIsActive() != null) {
            component.setIsActive(request.getIsActive());
        }

        AssessmentComponent updated = assessmentComponentRepository.save(component);
        refreshTotal(component.getScheme());
        auditLogService.record(
                "COMPONENT_UPDATED",
                "Component: " + updated.getDisplayName() + " (" + updated.getScheme().getSubject().getCode() + ")",
                updated.getScheme().getSubject().getDepartment(),
                "Updated component " + updated.getComponentCode() + " (Max: " + updated.getMaxRawMarks() + ", Weight: " + updated.getWeightagePercent() + "%).",
                "Info",
                currentUsername
        );
        return mapComponentToResponse(updated);
    }

    @Override
    @Transactional
    public void deleteComponent(Long componentId, String currentUsername) {
        AssessmentComponent component = assessmentComponentRepository.findById(componentId)
                .orElseThrow(() -> new IllegalArgumentException("Assessment component not found with ID: " + componentId));

        departmentScopeService.validateAccess(currentUsername, component.getScheme().getSubject().getDepartment());

        component.setIsActive(false);
        assessmentComponentRepository.save(component);
        refreshTotal(component.getScheme());
        auditLogService.record(
                "COMPONENT_REMOVED",
                "Component: " + component.getDisplayName() + " (" + component.getScheme().getSubject().getCode() + ")",
                component.getScheme().getSubject().getDepartment(),
                "Deactivated assessment component " + component.getComponentCode() + ".",
                "Warning",
                currentUsername
        );
    }

    private void refreshTotal(AssessmentScheme scheme) {
        scheme.setTotalMaxMarks(totalFor(scheme, assessmentComponentRepository.findBySchemeIdOrderBySequenceOrderAsc(scheme.getId())));
    }

    private java.math.BigDecimal totalFor(AssessmentScheme scheme, List<AssessmentComponent> components) {
        return components.stream().filter(c -> Boolean.TRUE.equals(c.getIsActive()))
                .map(c -> "WEIGHTED_PERCENTAGE".equalsIgnoreCase(scheme.getCalculationMethod())
                        ? c.getWeightagePercent() : c.getMaxRawMarks())
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
    }

    private AssessmentSchemeResponse mapToResponse(AssessmentScheme scheme) {
        List<AssessmentComponent> components = assessmentComponentRepository.findBySchemeIdOrderBySequenceOrderAsc(scheme.getId());
        List<AssessmentComponentResponse> compResponses = components.stream()
                .map(this::mapComponentToResponse)
                .collect(Collectors.toList());

        Subject subject = scheme.getSubject();
        Integer semNum = subject.getSemester() != null ? subject.getSemester().getSemesterNumber() : 3;

        return AssessmentSchemeResponse.builder()
                .id(scheme.getId())
                .subjectId(subject.getId())
                .subjectCode(subject.getCode())
                .subjectName(subject.getName())
                .department(subject.getDepartment())
                .semesterNumber(semNum)
                .schemeName(scheme.getSchemeName())
                .academicYear(scheme.getAcademicYear())
                .calculationMethod(scheme.getCalculationMethod())
                .totalMaxMarks(totalFor(scheme, components))
                .overallPassingPercentage(scheme.getOverallPassingPercentage())
                .remediationThresholdPercentage(scheme.getRemediationThresholdPercentage())
                .status(scheme.getStatus())
                .components(compResponses)
                .build();
    }

    private AssessmentComponentResponse mapComponentToResponse(AssessmentComponent c) {
        return AssessmentComponentResponse.builder()
                .id(c.getId())
                .schemeId(c.getScheme().getId())
                .componentCode(c.getComponentCode())
                .displayName(c.getDisplayName())
                .category(c.getCategory())
                .maxRawMarks(c.getMaxRawMarks())
                .weightagePercent(c.getWeightagePercent())
                .passingMarks(c.getPassingMarks())
                .isMandatory(c.getIsMandatory())
                .sequenceOrder(c.getSequenceOrder())
                .isActive(c.getIsActive())
                .build();
    }
}
