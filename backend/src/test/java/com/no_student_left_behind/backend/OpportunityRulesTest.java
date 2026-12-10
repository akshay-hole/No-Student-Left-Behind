package com.no_student_left_behind.backend;

import com.no_student_left_behind.backend.dto.OpportunityRequest;
import com.no_student_left_behind.backend.entity.StudentOpportunityProgress;
import com.no_student_left_behind.backend.service.OpportunityRules;
import com.no_student_left_behind.backend.service.OpportunityRules.Relevance;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Pure rules for learning opportunities: no Spring context, no database. */
class OpportunityRulesTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

    private static OpportunityRequest.OpportunityRequestBuilder valid() {
        return OpportunityRequest.builder().title("NPTEL Operating Systems").provider("NPTEL")
                .externalUrl("https://onlinecourses.nptel.ac.in/os").advisoryPointsReward(150);
    }

    private static OpportunityRules.StudentContext context() {
        return new OpportunityRules.StudentContext("Computer Engineering",
                Map.of(12L, "Virtual Memory"),          // open weak topic
                Map.of(1L, 1),                           // subject 1 (OS) has one open weak topic
                Map.of(1L, 81.0, 2L, 55.0, 3L, 88.0),    // OS 81%, DBMS 55%, CN 88%
                Set.of(1L, 2L, 3L),
                70.0);
    }

    private static OpportunityRules.Target target(Long subjectId, String name, Map<Long, String> topics) {
        return new OpportunityRules.Target(subjectId, name, topics, "Computer Engineering", null, true);
    }

    @Test
    void normalizeTrimsAndAppliesDefaults() {
        OpportunityRequest r = OpportunityRules.normalize(OpportunityRequest.builder()
                .title("  Cloud Basics ").provider(" AWS ").category("webinar").domain("  ").build());
        assertEquals("Cloud Basics", r.getTitle());
        assertEquals("AWS", r.getProvider());
        assertEquals("WEBINAR", r.getCategory());
        assertNull(r.getDomain());
        assertEquals(OpportunityRules.DEFAULT_POINTS, r.getAdvisoryPointsReward());
        assertEquals(List.of(), r.getTopicIds());
    }

    @Test
    void validRequestHasNoErrors() {
        assertEquals(List.of(), OpportunityRules.validate(OpportunityRules.normalize(valid().build()), TODAY, null));
    }

    @Test
    void validationCatchesEveryProblem() {
        OpportunityRequest bad = OpportunityRules.normalize(OpportunityRequest.builder()
                .title(" ").provider(null).category("party").externalUrl("javascript:alert(1)")
                .deadlineDate(TODAY.minusDays(1)).advisoryPointsReward(9999).estimatedHours(0)
                .topicIds(List.of(5L)).build());
        List<String> errors = OpportunityRules.validate(bad, TODAY, null);
        assertEquals(8, errors.size(), errors.toString());
    }

    @Test
    void unchangedPastDeadlineIsAllowedWhenEditing() {
        LocalDate past = TODAY.minusDays(3);
        OpportunityRequest r = OpportunityRules.normalize(valid().deadlineDate(past).build());
        assertEquals(List.of(), OpportunityRules.validate(r, TODAY, past));
        assertEquals(1, OpportunityRules.validate(r, TODAY, null).size());
    }

    @Test
    void onlyHttpLinksAreAccepted() {
        assertTrue(OpportunityRules.isHttpUrl("https://coursera.org/learn/x"));
        assertTrue(OpportunityRules.isHttpUrl("http://college.edu/cert/42"));
        assertFalse(OpportunityRules.isHttpUrl("ftp://files.example.com/a"));
        assertFalse(OpportunityRules.isHttpUrl("javascript:alert(1)"));
        assertFalse(OpportunityRules.isHttpUrl("not a url"));
        assertFalse(OpportunityRules.isHttpUrl(null));
    }

    @Test
    void visibilityRespectsActiveDeadlineAndDepartment() {
        OpportunityRules.Target open = new OpportunityRules.Target(null, null, Map.of(), null, TODAY, true);
        assertTrue(OpportunityRules.isVisible(open, "Mechanical Engineering", TODAY));
        OpportunityRules.Target closed = new OpportunityRules.Target(null, null, Map.of(), null, TODAY.minusDays(1), true);
        assertFalse(OpportunityRules.isVisible(closed, "Computer Engineering", TODAY));
        OpportunityRules.Target archived = new OpportunityRules.Target(null, null, Map.of(), null, null, false);
        assertFalse(OpportunityRules.isVisible(archived, "Computer Engineering", TODAY));
        OpportunityRules.Target cs = new OpportunityRules.Target(null, null, Map.of(), "Department of Computer Engineering", null, true);
        assertTrue(OpportunityRules.isVisible(cs, "computer engineering", TODAY));
        assertFalse(OpportunityRules.isVisible(cs, "Mechanical Engineering", TODAY));
        assertFalse(OpportunityRules.isVisible(cs, null, TODAY));
    }

    @Test
    void weakTopicMatchNamesTheTopic() {
        OpportunityRules.Match m = OpportunityRules.match(target(1L, "Operating Systems", Map.of(11L, "Scheduling", 12L, "Virtual Memory")), context());
        assertEquals(Relevance.WEAK_TOPIC, m.relevance());
        assertEquals(List.of("Targets your open weak topic: Virtual Memory"), m.reasons());
    }

    @Test
    void subjectGapUsesRecordedMarksAndWeakTopicCounts() {
        OpportunityRules.Match dbms = OpportunityRules.match(target(2L, "DBMS", Map.of()), context());
        assertEquals(Relevance.SUBJECT_GAP, dbms.relevance());
        assertEquals(List.of("DBMS: 55% recorded, below the 70% benchmark"), dbms.reasons());

        OpportunityRules.Match os = OpportunityRules.match(target(1L, "Operating Systems", Map.of(11L, "Scheduling")), context());
        assertEquals(Relevance.SUBJECT_GAP, os.relevance());
        assertEquals(List.of("Operating Systems: 1 open weak topic"), os.reasons());
    }

    @Test
    void otherMatchesNeverInventAScore() {
        assertEquals(Relevance.CURRENT_SUBJECT, OpportunityRules.match(target(3L, "Networks", Map.of()), context()).relevance());
        assertEquals(Relevance.OTHER, OpportunityRules.match(target(9L, "Compilers", Map.of()), context()).relevance());
        OpportunityRules.Match general = OpportunityRules.match(target(null, null, Map.of()), context());
        assertEquals(Relevance.GENERAL, general.relevance());
        assertEquals(List.of("Open to all students"), general.reasons());
        assertTrue(general.reasons().stream().noneMatch(r -> r.contains("match")));
    }

    @Test
    void progressStateMachine() {
        assertEquals(StudentOpportunityProgress.SAVED, OpportunityRules.nextStatus(null, OpportunityRules.SAVE));
        assertEquals(StudentOpportunityProgress.ENROLLED, OpportunityRules.nextStatus(StudentOpportunityProgress.SAVED, OpportunityRules.ENROLL));
        assertEquals(StudentOpportunityProgress.COMPLETION_SUBMITTED,
                OpportunityRules.nextStatus(StudentOpportunityProgress.ENROLLED, OpportunityRules.SUBMIT_COMPLETION));
        assertEquals(StudentOpportunityProgress.ENROLLED,
                OpportunityRules.nextStatus(StudentOpportunityProgress.COMPLETION_SUBMITTED, OpportunityRules.WITHDRAW_SUBMISSION));
        assertEquals(StudentOpportunityProgress.COMPLETION_SUBMITTED,
                OpportunityRules.nextStatus(StudentOpportunityProgress.REJECTED, OpportunityRules.SUBMIT_COMPLETION));
        assertNull(OpportunityRules.nextStatus(StudentOpportunityProgress.ENROLLED, OpportunityRules.REMOVE));

        assertThrows(IllegalStateException.class, () -> OpportunityRules.nextStatus(StudentOpportunityProgress.SAVED, OpportunityRules.SAVE));
        assertThrows(IllegalStateException.class,
                () -> OpportunityRules.nextStatus(StudentOpportunityProgress.COMPLETION_SUBMITTED, OpportunityRules.SUBMIT_COMPLETION));
        assertThrows(IllegalStateException.class,
                () -> OpportunityRules.nextStatus(StudentOpportunityProgress.COMPLETION_SUBMITTED, OpportunityRules.REMOVE));
        assertThrows(IllegalArgumentException.class, () -> OpportunityRules.nextStatus(null, "HACK"));
    }

    @Test
    void verifiedIsFinal() {
        for (String action : OpportunityRules.STUDENT_ACTIONS) {
            assertThrows(IllegalStateException.class,
                    () -> OpportunityRules.nextStatus(StudentOpportunityProgress.VERIFIED, action), action);
        }
    }

    @Test
    void deadlineLabels() {
        assertNull(OpportunityRules.deadlineLabel(null, TODAY));
        assertEquals("Closes today", OpportunityRules.deadlineLabel(TODAY, TODAY));
        assertEquals("Closes 28 Dec 2026", OpportunityRules.deadlineLabel(LocalDate.of(2026, 12, 28), TODAY));
        assertEquals("Closed 1 Dec 2026", OpportunityRules.deadlineLabel(LocalDate.of(2026, 12, 1), TODAY));
    }
}
