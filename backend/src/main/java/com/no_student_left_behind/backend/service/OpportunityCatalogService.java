package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.config.InstitutionalPolicyProperties;
import com.no_student_left_behind.backend.dto.OpportunityAdminDto;
import com.no_student_left_behind.backend.dto.OpportunityClaimDto;
import com.no_student_left_behind.backend.dto.OpportunityRequest;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.*;
import com.no_student_left_behind.backend.security.StudentSecurityService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

/**
 * Staff side of learning opportunities (FR-STU-10): curate the catalogue and verify students'
 * completion claims. Advisory points are awarded only here, once, on verification.
 *
 * Scope: an opportunity tied to a subject is managed by whoever manages that subject (same rule
 * as the question bank); a department-wide one by that department's admins; a college-wide one
 * (no subject, no department) by ADMIN only.
 */
@Service
@RequiredArgsConstructor
public class OpportunityCatalogService {

    private final LearningOpportunityRepository opportunityRepository;
    private final StudentOpportunityProgressRepository progressRepository;
    private final SyllabusTopicRepository topicRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final AdvisoryPointsLedgerRepository pointsLedgerRepository;
    private final StaffScopeService staffScopeService;
    private final StudentSecurityService studentSecurityService;
    private final AuditLogService auditLogService;
    private final InstitutionalPolicyProperties policy;

    private static final String DENIED = "Only faculty and administrators can manage learning opportunities.";
    private static final String ITEM_DENIED = "You do not manage this learning opportunity.";
    private static final String SUBJECT_DENIED = "You do not manage this subject.";
    public static final String LEDGER_ACTIVITY = "OPPORTUNITY_COMPLETION";

    // ------------------------------------------------------------------ reads

    /** Subjects (with topics) and departments the caller can target, for the editor form. */
    @Transactional(readOnly = true)
    public Map<String, Object> options(UserDetails userDetails) {
        StaffScopeService.Actor a = staffScopeService.actor(userDetails, DENIED);
        List<Map<String, Object>> subjects = new ArrayList<>();
        for (Subject s : staffScopeService.manageableSubjects(a)) {
            List<Map<String, Object>> topics = topicRepository.findBySubjectId(s.getId()).stream()
                    .filter(t -> !Boolean.FALSE.equals(t.getIsActive()))
                    .sorted(Comparator.comparing((SyllabusTopic t) -> t.getUnitNumber() == null ? Integer.MAX_VALUE : t.getUnitNumber())
                            .thenComparing(t -> t.getTitle() == null ? "" : t.getTitle()))
                    .map(t -> {
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("id", t.getId());
                        m.put("unitNumber", t.getUnitNumber());
                        m.put("title", t.getTitle());
                        return m;
                    }).toList();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("code", s.getCode());
            m.put("name", s.getName());
            m.put("department", s.getDepartment());
            m.put("topics", topics);
            subjects.add(m);
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("subjects", subjects);
        res.put("departments", staffScopeService.manageableDepartments(a));
        res.put("canCreateDepartmentWide", a.staffAdmin());
        res.put("canCreateCollegeWide", a.admin());
        res.put("categories", new TreeSet<>(OpportunityRules.CATEGORIES));
        res.put("maxPoints", OpportunityRules.MAX_POINTS);
        return res;
    }

    /** Catalogue items the caller manages, newest first. */
    @Transactional(readOnly = true)
    public List<OpportunityAdminDto> list(UserDetails userDetails) {
        StaffScopeService.Actor a = staffScopeService.actor(userDetails, DENIED);
        Map<Long, Map<String, Long>> counts = new HashMap<>();
        for (Object[] row : progressRepository.countByOpportunityAndStatus()) {
            counts.computeIfAbsent((Long) row[0], k -> new LinkedHashMap<>()).put((String) row[1], (Long) row[2]);
        }
        LocalDate today = today();
        java.util.function.Predicate<LearningOpportunity> manages = manageFilter(a);
        return opportunityRepository.findAllWithDetails().stream()
                .filter(manages)
                .sorted(Comparator.comparing((LearningOpportunity o) -> o.getCreatedAt() == null ? LocalDateTime.MIN : o.getCreatedAt())
                        .reversed().thenComparing(LearningOpportunity::getId, Comparator.reverseOrder()))
                .map(o -> toAdminDto(o, counts.getOrDefault(o.getId(), Map.of()), today))
                .toList();
    }

    /** Completion claims waiting for review that the caller may decide. */
    @Transactional(readOnly = true)
    public List<OpportunityClaimDto> pendingClaims(UserDetails userDetails) {
        StaffScopeService.Actor a = staffScopeService.actor(userDetails, DENIED);
        java.util.function.Predicate<LearningOpportunity> manages = manageFilter(a);
        return progressRepository.findByStatusWithDetails(StudentOpportunityProgress.COMPLETION_SUBMITTED).stream()
                .filter(p -> manages.test(p.getOpportunity()) && inStudentScope(userDetails, p.getStudentProfile()))
                .map(OpportunityCatalogService::toClaimDto)
                .toList();
    }

    // ------------------------------------------------------------------ catalogue writes

    @Transactional
    public OpportunityAdminDto create(UserDetails userDetails, OpportunityRequest raw) {
        StaffScopeService.Actor a = staffScopeService.actor(userDetails, DENIED);
        OpportunityRequest r = OpportunityRules.normalize(raw);
        requireValid(OpportunityRules.validate(r, today(), null));

        LearningOpportunity o = LearningOpportunity.builder().createdBy(a.username()).build();
        apply(a, o, r);
        o.setUpdatedBy(a.username());
        o = opportunityRepository.save(o);
        audit(a, "OPPORTUNITY_CREATED", o, "Created \"" + o.getTitle() + "\" (" + o.getCategory() + ", "
                + o.getAdvisoryPointsReward() + " pts)");
        return toAdminDto(o, Map.of(), today());
    }

    @Transactional
    public OpportunityAdminDto update(UserDetails userDetails, Long id, OpportunityRequest raw) {
        StaffScopeService.Actor a = staffScopeService.actor(userDetails, DENIED);
        LearningOpportunity o = requireManaged(a, id);
        OpportunityRequest r = OpportunityRules.normalize(raw);
        requireValid(OpportunityRules.validate(r, today(), o.getDeadlineDate()));
        apply(a, o, r);
        o.setUpdatedBy(a.username());
        o = opportunityRepository.save(o);
        audit(a, "OPPORTUNITY_UPDATED", o, "Updated \"" + o.getTitle() + "\"");
        return toAdminDto(o, countsFor(o.getId()), today());
    }

    /** Archive (hide from students) or restore. Items are never deleted: progress and points refer to them. */
    @Transactional
    public OpportunityAdminDto setActive(UserDetails userDetails, Long id, boolean active) {
        StaffScopeService.Actor a = staffScopeService.actor(userDetails, DENIED);
        LearningOpportunity o = requireManaged(a, id);
        o.setIsActive(active);
        o.setUpdatedBy(a.username());
        o = opportunityRepository.save(o);
        audit(a, active ? "OPPORTUNITY_RESTORED" : "OPPORTUNITY_ARCHIVED", o,
                (active ? "Restored" : "Archived") + " \"" + o.getTitle() + "\"");
        return toAdminDto(o, countsFor(o.getId()), today());
    }

    // ------------------------------------------------------------------ claim review

    @Transactional
    public OpportunityClaimDto verify(UserDetails userDetails, Long progressId, String note) {
        StaffScopeService.Actor a = staffScopeService.actor(userDetails, DENIED);
        StudentOpportunityProgress p = requireReviewable(a, userDetails, progressId);
        LearningOpportunity o = p.getOpportunity();
        StudentProfile student = p.getStudentProfile();

        int points = o.getAdvisoryPointsReward() == null ? 0 : Math.max(0, o.getAdvisoryPointsReward());
        p.setStatus(StudentOpportunityProgress.VERIFIED);
        p.setReviewerNote(trimTo(note, 1000));
        p.setReviewedBy(a.username());
        p.setReviewedAt(LocalDateTime.now());
        p.setPointsAwarded(points);
        progressRepository.saveAndFlush(p); // optimistic lock is checked here, before any points move

        if (points > 0) {
            int balance = (student.getTotalAdvisoryPoints() == null ? 0 : student.getTotalAdvisoryPoints()) + points;
            student.setTotalAdvisoryPoints(balance);
            studentProfileRepository.save(student);
            pointsLedgerRepository.save(AdvisoryPointsLedger.builder()
                    .studentProfile(student)
                    .pointsDelta(points)
                    .runningBalance(balance)
                    .activityType(LEDGER_ACTIVITY)
                    .referenceId("OPP-" + p.getId())
                    .description(trimTo("Verified completion: " + o.getTitle() + " (" + o.getProvider() + ")", 255))
                    .recordedAt(LocalDateTime.now())
                    .build());
        }
        audit(a, "OPPORTUNITY_COMPLETION_VERIFIED", o, "Verified " + describeStudent(student) + " for \""
                + o.getTitle() + "\" (+" + points + " pts)");
        return toClaimDto(p);
    }

    @Transactional
    public OpportunityClaimDto reject(UserDetails userDetails, Long progressId, String reason) {
        StaffScopeService.Actor a = staffScopeService.actor(userDetails, DENIED);
        String why = trimTo(reason, 1000);
        if (why == null) throw new IllegalArgumentException("Give the student a reason so they can fix and resubmit.");
        StudentOpportunityProgress p = requireReviewable(a, userDetails, progressId);
        p.setStatus(StudentOpportunityProgress.REJECTED);
        p.setReviewerNote(why);
        p.setReviewedBy(a.username());
        p.setReviewedAt(LocalDateTime.now());
        p.setPointsAwarded(null);
        progressRepository.saveAndFlush(p);
        audit(a, "OPPORTUNITY_COMPLETION_REJECTED", p.getOpportunity(), "Returned " + describeStudent(p.getStudentProfile())
                + " for \"" + p.getOpportunity().getTitle() + "\": " + why, "Warning");
        return toClaimDto(p);
    }

    // ------------------------------------------------------------------ scope

    boolean canManage(StaffScopeService.Actor a, LearningOpportunity o) {
        if (o.getSubject() != null) return staffScopeService.canManageSubject(a, o.getSubject());
        if (o.getDepartment() != null && !o.getDepartment().isBlank()) return staffScopeService.canManageDepartment(a, o.getDepartment());
        return a.admin();
    }

    /** Same rule as {@link #canManage}, with the caller's scope loaded once for a whole list. */
    java.util.function.Predicate<LearningOpportunity> manageFilter(StaffScopeService.Actor a) {
        if (a.admin()) return o -> true;
        Set<Long> subjectIds = new HashSet<>();
        staffScopeService.manageableSubjects(a).forEach(s -> subjectIds.add(s.getId()));
        Set<String> departments = new HashSet<>();
        staffScopeService.manageableDepartments(a).forEach(d -> departments.add(d.trim().toLowerCase(Locale.ROOT)));
        return o -> {
            if (o.getSubject() != null) {
                return subjectIds.contains(o.getSubject().getId())
                        || (o.getSubject().getDepartment() != null
                            && departments.contains(o.getSubject().getDepartment().trim().toLowerCase(Locale.ROOT)));
            }
            return o.getDepartment() != null && departments.contains(o.getDepartment().trim().toLowerCase(Locale.ROOT));
        };
    }

    private boolean inStudentScope(UserDetails userDetails, StudentProfile student) {
        try {
            studentSecurityService.requireStaffScope(userDetails, student);
            return true;
        } catch (AccessDeniedException e) {
            return false;
        }
    }

    private LearningOpportunity requireManaged(StaffScopeService.Actor a, Long id) {
        LearningOpportunity o = opportunityRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new IllegalArgumentException("Learning opportunity not found: " + id));
        if (!canManage(a, o)) throw new AccessDeniedException(ITEM_DENIED);
        return o;
    }

    private StudentOpportunityProgress requireReviewable(StaffScopeService.Actor a, UserDetails userDetails, Long progressId) {
        StudentOpportunityProgress p = progressRepository.findByIdWithDetails(progressId)
                .orElseThrow(() -> new IllegalArgumentException("Completion claim not found: " + progressId));
        if (!canManage(a, p.getOpportunity())) throw new AccessDeniedException(ITEM_DENIED);
        studentSecurityService.requireStaffScope(userDetails, p.getStudentProfile());
        if (!StudentOpportunityProgress.COMPLETION_SUBMITTED.equals(p.getStatus())) {
            throw new IllegalStateException("This claim is no longer waiting for review (status: " + p.getStatus() + ").");
        }
        return p;
    }

    /** Copies a validated request onto the entity, resolving and authorising subject / department. */
    private void apply(StaffScopeService.Actor a, LearningOpportunity o, OpportunityRequest r) {
        if (r.getSubjectId() != null) {
            Subject subject = staffScopeService.requireSubject(a, r.getSubjectId(), SUBJECT_DENIED);
            Set<SyllabusTopic> topics = new HashSet<>();
            if (!r.getTopicIds().isEmpty()) {
                Map<Long, SyllabusTopic> byId = new HashMap<>();
                topicRepository.findBySubjectId(subject.getId()).forEach(t -> byId.put(t.getId(), t));
                for (Long topicId : r.getTopicIds()) {
                    SyllabusTopic t = byId.get(topicId);
                    if (t == null) throw new IllegalArgumentException("Topic " + topicId + " is not part of " + subject.getName() + ".");
                    topics.add(t);
                }
            }
            o.setSubject(subject);
            o.getTopics().clear();
            o.getTopics().addAll(topics);
            o.setDepartment(subject.getDepartment()); // only that department's students see it
        } else {
            if (r.getDepartment() == null) {
                if (!a.admin()) {
                    throw new AccessDeniedException(a.deptAdmin()
                            ? "Choose one of your departments, or link the opportunity to a subject."
                            : "Link the opportunity to one of your subjects.");
                }
            } else if (!staffScopeService.canManageDepartment(a, r.getDepartment())) {
                throw new AccessDeniedException("You do not administer the " + r.getDepartment() + " department.");
            }
            o.setSubject(null);
            o.getTopics().clear();
            o.setDepartment(r.getDepartment());
        }
        o.setTitle(r.getTitle());
        o.setProvider(r.getProvider());
        o.setCategory(r.getCategory());
        o.setDomain(r.getDomain());
        o.setDescription(r.getDescription());
        o.setBadgeText(r.getBadgeText());
        o.setExternalUrl(r.getExternalUrl());
        o.setDeadlineDate(r.getDeadlineDate());
        o.setDeadlineStr(null); // the label is derived from deadlineDate
        o.setAdvisoryPointsReward(r.getAdvisoryPointsReward());
        o.setEstimatedHours(r.getEstimatedHours());
        if (o.getIsActive() == null) o.setIsActive(true);
    }

    // ------------------------------------------------------------------ helpers

    private Map<String, Long> countsFor(Long opportunityId) {
        Map<String, Long> m = new LinkedHashMap<>();
        for (Object[] row : progressRepository.countByOpportunityAndStatus()) {
            if (opportunityId.equals(row[0])) m.put((String) row[1], (Long) row[2]);
        }
        return m;
    }

    private LocalDate today() {
        return LocalDate.now(ZoneId.of(policy.getInstitutionTimezone()));
    }

    private static void requireValid(List<String> errors) {
        if (!errors.isEmpty()) throw new IllegalArgumentException(String.join(" ", errors));
    }

    private static String trimTo(String s, int max) {
        if (s == null) return null;
        String t = s.trim();
        if (t.isEmpty()) return null;
        return t.length() > max ? t.substring(0, max) : t;
    }

    private static String describeStudent(StudentProfile s) {
        return s.getRollNumber() != null ? s.getRollNumber() : "student #" + s.getId();
    }

    private void audit(StaffScopeService.Actor a, String action, LearningOpportunity o, String details) {
        audit(a, action, o, details, "Info");
    }

    private void audit(StaffScopeService.Actor a, String action, LearningOpportunity o, String details, String severity) {
        auditLogService.record(action, "LearningOpportunity#" + o.getId(), o.getDepartment(), details, severity, a.username());
    }

    static OpportunityAdminDto toAdminDto(LearningOpportunity o, Map<String, Long> counts, LocalDate today) {
        List<SyllabusTopic> topics = o.getTopics() == null ? List.of() : o.getTopics().stream()
                .sorted(Comparator.comparing((SyllabusTopic t) -> t.getUnitNumber() == null ? Integer.MAX_VALUE : t.getUnitNumber())
                        .thenComparing(SyllabusTopic::getId))
                .toList();
        Subject s = o.getSubject();
        return OpportunityAdminDto.builder()
                .id(o.getId())
                .title(o.getTitle())
                .provider(o.getProvider())
                .category(o.getCategory())
                .domain(o.getDomain())
                .description(o.getDescription())
                .badgeText(o.getBadgeText())
                .externalUrl(o.getExternalUrl())
                .deadlineDate(o.getDeadlineDate())
                .expired(OpportunityRules.isExpired(o.getDeadlineDate(), today))
                .advisoryPointsReward(o.getAdvisoryPointsReward())
                .estimatedHours(o.getEstimatedHours())
                .subjectId(s != null ? s.getId() : null)
                .subjectCode(s != null ? s.getCode() : null)
                .subjectName(s != null ? s.getName() : null)
                .topicIds(topics.stream().map(SyllabusTopic::getId).toList())
                .topicTitles(topics.stream().map(SyllabusTopic::getTitle).toList())
                .department(o.getDepartment())
                .active(!Boolean.FALSE.equals(o.getIsActive()))
                .createdBy(o.getCreatedBy())
                .updatedBy(o.getUpdatedBy())
                .updatedAt(o.getUpdatedAt())
                .progressCounts(counts)
                .build();
    }

    static OpportunityClaimDto toClaimDto(StudentOpportunityProgress p) {
        StudentProfile s = p.getStudentProfile();
        User u = s.getUser();
        String name = u != null ? ((u.getFirstName() == null ? "" : u.getFirstName()) + " "
                + (u.getLastName() == null ? "" : u.getLastName())).trim() : "";
        LearningOpportunity o = p.getOpportunity();
        return OpportunityClaimDto.builder()
                .id(p.getId())
                .status(p.getStatus())
                .studentProfileId(s.getId())
                .studentName(name.isEmpty() ? describeStudent(s) : name)
                .rollNumber(s.getRollNumber())
                .branch(s.getBranch())
                .opportunityId(o.getId())
                .opportunityTitle(o.getTitle())
                .provider(o.getProvider())
                .category(o.getCategory())
                .subjectName(o.getSubject() != null ? o.getSubject().getName() : null)
                .points(o.getAdvisoryPointsReward())
                .evidenceUrl(p.getEvidenceUrl())
                .studentNote(p.getStudentNote())
                .submittedAt(p.getSubmittedAt())
                .reviewerNote(p.getReviewerNote())
                .reviewedBy(p.getReviewedBy())
                .reviewedAt(p.getReviewedAt())
                .pointsAwarded(p.getPointsAwarded())
                .build();
    }
}
