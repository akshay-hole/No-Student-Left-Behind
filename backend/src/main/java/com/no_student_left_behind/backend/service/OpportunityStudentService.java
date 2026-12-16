package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.config.InstitutionalPolicyProperties;
import com.no_student_left_behind.backend.dto.OpportunityDto;
import com.no_student_left_behind.backend.dto.StudentCourseMarksDto;
import com.no_student_left_behind.backend.dto.StudentTranscriptDto;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.LearningOpportunityRepository;
import com.no_student_left_behind.backend.repository.StudentOpportunityProgressRepository;
import com.no_student_left_behind.backend.repository.StudentWeakTopicRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

/**
 * Student side of learning opportunities (FR-STU-10). Each opportunity is explained with real
 * reasons from the student's open weak topics and recorded marks; there is no invented match
 * percentage. Students track their own progress; points come only from staff verification.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OpportunityStudentService {

    private final LearningOpportunityRepository opportunityRepository;
    private final StudentOpportunityProgressRepository progressRepository;
    private final StudentWeakTopicRepository weakTopicRepository;
    private final StudentAcademicService studentAcademicService;
    private final InstitutionalPolicyProperties policy;

    /**
     * Opportunities visible to the student (active, open, for their department) plus anything they
     * are already tracking, most relevant first.
     */
    @Transactional(readOnly = true)
    public List<OpportunityDto> listForStudent(StudentProfile profile) {
        if (profile == null) return List.of();
        LocalDate today = today();
        OpportunityRules.StudentContext context = contextFor(profile);

        Map<Long, StudentOpportunityProgress> progress = new HashMap<>();
        progressRepository.findByStudentProfileIdWithOpportunity(profile.getId())
                .forEach(p -> progress.put(p.getOpportunity().getId(), p));

        Map<Long, LearningOpportunity> shown = new LinkedHashMap<>();
        for (LearningOpportunity o : opportunityRepository.findActiveWithDetails()) {
            if (OpportunityRules.isVisible(target(o), profile.getBranch(), today) || progress.containsKey(o.getId())) {
                shown.put(o.getId(), o);
            }
        }
        // Tracked items that were archived since still belong in the student's history.
        for (Long id : progress.keySet()) {
            if (!shown.containsKey(id)) {
                opportunityRepository.findByIdWithDetails(id).ifPresent(o -> shown.put(id, o));
            }
        }

        return shown.values().stream()
                .map(o -> toDto(o, OpportunityRules.match(target(o), context), progress.get(o.getId()), today))
                .sorted(Comparator
                        .comparing((OpportunityDto d) -> OpportunityRules.Relevance.valueOf(d.getRelevance()).ordinal())
                        .thenComparing(OpportunityDto::getDeadlineDate, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(d -> d.getTitle() == null ? "" : d.getTitle(), String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /** Applies a student action (SAVE, ENROLL, SUBMIT_COMPLETION, WITHDRAW_SUBMISSION, REMOVE). */
    @Transactional
    public OpportunityDto act(StudentProfile profile, Long opportunityId, String rawAction, String evidenceUrl, String note) {
        if (profile == null) throw new IllegalArgumentException("No student profile is linked to this account.");
        String action = rawAction == null ? "" : rawAction.trim().toUpperCase(Locale.ROOT);
        if (!OpportunityRules.STUDENT_ACTIONS.contains(action)) {
            throw new IllegalArgumentException("Unknown action. Use one of " + new TreeSet<>(OpportunityRules.STUDENT_ACTIONS) + ".");
        }
        LocalDate today = today();
        LearningOpportunity o = opportunityRepository.findByIdWithDetails(opportunityId)
                .orElseThrow(() -> new IllegalArgumentException("Learning opportunity not found: " + opportunityId));
        StudentOpportunityProgress p = progressRepository
                .findByStudentProfileIdAndOpportunityId(profile.getId(), opportunityId).orElse(null);

        // Students can only start tracking something they can actually see.
        if (p == null && !OpportunityRules.isVisible(target(o), profile.getBranch(), today)) {
            throw new IllegalArgumentException("This opportunity is closed or not offered to your department.");
        }

        String next = OpportunityRules.nextStatus(p == null ? null : p.getStatus(), action);
        if (next == null) {
            progressRepository.delete(p);
            return toDto(o, OpportunityRules.match(target(o), contextFor(profile)), null, today);
        }

        if (p == null) {
            p = StudentOpportunityProgress.builder().studentProfile(profile).opportunity(o).build();
        }
        if (OpportunityRules.SUBMIT_COMPLETION.equals(action)) {
            String url = evidenceUrl == null ? null : evidenceUrl.trim();
            if (!OpportunityRules.isHttpUrl(url)) {
                throw new IllegalArgumentException("Add a link to your certificate or completion proof (a full http(s) URL).");
            }
            String cleanNote = note == null || note.isBlank() ? null : note.trim();
            if (cleanNote != null && cleanNote.length() > 1000) {
                throw new IllegalArgumentException("Note must be at most 1000 characters.");
            }
            p.setEvidenceUrl(url);
            p.setStudentNote(cleanNote);
            p.setSubmittedAt(LocalDateTime.now());
            p.setReviewerNote(null);
            p.setReviewedBy(null);
            p.setReviewedAt(null);
        } else if (OpportunityRules.WITHDRAW_SUBMISSION.equals(action)) {
            p.setSubmittedAt(null);
        }
        p.setStatus(next);
        p = progressRepository.save(p);
        return toDto(o, OpportunityRules.match(target(o), contextFor(profile)), p, today);
    }

    // ------------------------------------------------------------------ context

    /** The student's open weak topics and current-semester marks, from recorded data only. */
    OpportunityRules.StudentContext contextFor(StudentProfile profile) {
        Map<Long, String> weakTopics = new HashMap<>();
        Map<Long, Integer> weakBySubject = new HashMap<>();
        for (StudentWeakTopic w : weakTopicRepository.findByStudentProfileIdAndIsResolvedFalse(profile.getId())) {
            if (w.getTopic() != null) weakTopics.put(w.getTopic().getId(), w.getTopic().getTitle());
            if (w.getSubject() != null) weakBySubject.merge(w.getSubject().getId(), 1, Integer::sum);
        }

        Map<Long, Double> percentages = new HashMap<>();
        Set<Long> currentSubjects = new HashSet<>();
        if (profile.getCurrentSemester() != null) {
            try {
                String username = profile.getUser() != null ? profile.getUser().getUsername() : null;
                StudentTranscriptDto transcript = studentAcademicService.getTranscript(username, profile.getId(), profile.getCurrentSemester());
                if (transcript != null && transcript.getCourses() != null) {
                    for (StudentCourseMarksDto c : transcript.getCourses()) {
                        if (c.getSubjectId() == null) continue;
                        currentSubjects.add(c.getSubjectId());
                        if (c.getOverallPercentage() != null) percentages.put(c.getSubjectId(), c.getOverallPercentage());
                    }
                }
            } catch (Exception e) {
                // Marks are optional context; weak topics still drive relevance without them.
                log.warn("Could not load marks for opportunity matching (student {}): {}", profile.getId(), e.getMessage());
            }
        }
        Double threshold = policy.getGapRemediationThresholdPercentage();
        return new OpportunityRules.StudentContext(profile.getBranch(), weakTopics, weakBySubject, percentages,
                currentSubjects, threshold == null ? 70.0 : threshold);
    }

    // ------------------------------------------------------------------ mapping

    static OpportunityRules.Target target(LearningOpportunity o) {
        Map<Long, String> topics = new LinkedHashMap<>();
        if (o.getTopics() != null) {
            o.getTopics().stream()
                    .sorted(Comparator.comparing((SyllabusTopic t) -> t.getUnitNumber() == null ? Integer.MAX_VALUE : t.getUnitNumber())
                            .thenComparing(SyllabusTopic::getId))
                    .forEach(t -> topics.put(t.getId(), t.getTitle()));
        }
        Subject s = o.getSubject();
        return new OpportunityRules.Target(s != null ? s.getId() : null, s != null ? s.getName() : null, topics,
                o.getDepartment(), o.getDeadlineDate(), !Boolean.FALSE.equals(o.getIsActive()));
    }

    static OpportunityDto toDto(LearningOpportunity o, OpportunityRules.Match match, StudentOpportunityProgress p, LocalDate today) {
        Subject s = o.getSubject();
        OpportunityRules.Target t = target(o);
        return OpportunityDto.builder()
                .id(o.getId())
                .title(o.getTitle())
                .provider(o.getProvider())
                .category(o.getCategory())
                .badge(o.getBadgeText())
                .domain(o.getDomain())
                .description(o.getDescription())
                .externalUrl(o.getExternalUrl())
                .deadline(OpportunityRules.deadlineLabel(o.getDeadlineDate(), today))
                .deadlineDate(o.getDeadlineDate())
                .expired(OpportunityRules.isExpired(o.getDeadlineDate(), today))
                .points(o.getAdvisoryPointsReward())
                .estimatedHours(o.getEstimatedHours())
                .subjectId(s != null ? s.getId() : null)
                .subjectCode(s != null ? s.getCode() : null)
                .subjectName(s != null ? s.getName() : null)
                .topicTitles(new ArrayList<>(t.topics().values()))
                .department(o.getDepartment())
                .relevance(match.relevance().name())
                .matchReasons(match.reasons())
                .progressStatus(p != null ? p.getStatus() : null)
                .evidenceUrl(p != null ? p.getEvidenceUrl() : null)
                .studentNote(p != null ? p.getStudentNote() : null)
                .reviewerNote(p != null ? p.getReviewerNote() : null)
                .pointsAwarded(p != null ? p.getPointsAwarded() : null)
                .build();
    }

    private LocalDate today() {
        return LocalDate.now(ZoneId.of(policy.getInstitutionTimezone()));
    }
}
