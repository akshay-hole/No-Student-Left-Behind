package com.no_student_left_behind.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.no_student_left_behind.backend.config.InstitutionalPolicyProperties;
import com.no_student_left_behind.backend.dto.AiQuizQuestionDto;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.*;
import com.no_student_left_behind.backend.service.AiService;
import com.no_student_left_behind.backend.service.impl.ReassessmentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Pure unit tests (no database) for the server-scored re-assessment loop.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReassessmentServiceTest {

    @Mock DiagnosticAttemptRepository attemptRepository;
    @Mock StudentProfileRepository studentProfileRepository;
    @Mock StudentWeakTopicRepository weakTopicRepository;
    @Mock DiagnosticQuestionRepository questionRepository;
    @Mock SubjectRepository subjectRepository;
    @Mock ReassessmentRecordRepository reassessmentRecordRepository;
    @Mock AdvisoryPointsLedgerRepository pointsLedgerRepository;
    @Mock AssignedMicroTaskRepository taskRepository;
    @Mock AiService aiService;
    @Spy InstitutionalPolicyProperties policy = new InstitutionalPolicyProperties();
    @Spy ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks ReassessmentServiceImpl service;

    private StudentProfile student;
    private StudentWeakTopic weakTopic;
    private DiagnosticAttempt savedAttempt;

    @BeforeEach
    void setUp() {
        student = StudentProfile.builder().id(1L).totalAdvisoryPoints(100).build();
        Subject subject = Subject.builder().id(7L).name("Operating Systems").code("CS501").build();
        SyllabusTopic topic = SyllabusTopic.builder().id(9L).title("Virtual Memory").subject(subject).build();
        weakTopic = StudentWeakTopic.builder().id(5L).studentProfile(student).topic(topic).subject(subject)
                .masteryScore(40.0).isResolved(false).build();

        when(studentProfileRepository.findById(1L)).thenReturn(Optional.of(student));
        when(weakTopicRepository.findById(5L)).thenReturn(Optional.of(weakTopic));
        when(questionRepository.findByTopicId(9L)).thenReturn(List.of());
        when(questionRepository.findByQuizSubjectId(7L)).thenReturn(List.of());
        when(aiService.generateRemedialAssignment(anyString(), anyList(), anyInt())).thenAnswer(inv -> fourQuestions());
        when(attemptRepository.save(any(DiagnosticAttempt.class))).thenAnswer(inv -> {
            DiagnosticAttempt a = inv.getArgument(0);
            if (a.getId() == null) a.setId(100L);
            savedAttempt = a;
            return a;
        });
        when(attemptRepository.findForSubmission(eq(100L), eq(1L))).thenAnswer(inv -> Optional.ofNullable(savedAttempt));
        when(taskRepository.findByStudentProfileIdOrderByDueDateAsc(1L)).thenReturn(List.of());
    }

    /** Correct answers are option indexes 0,1,2,3 for questions 1..4. */
    private static List<AiQuizQuestionDto> fourQuestions() {
        List<AiQuizQuestionDto> qs = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            qs.add(AiQuizQuestionDto.builder().id(i + 1).question("Q" + (i + 1))
                    .options(List.of("a", "b", "c", "d")).correctIndex(i).explanation("because " + i).build());
        }
        return qs;
    }

    @Test
    @DisplayName("Issued questions never expose answers and pre-score comes from the database")
    @SuppressWarnings("unchecked")
    void startHidesAnswersAndUsesDbPreScore() {
        Map<String, Object> res = service.startReassessment(1L, 5L, null, null);

        assertEquals(100L, res.get("attemptId"));
        assertEquals(40.0, res.get("preScore"));
        List<Map<String, Object>> questions = (List<Map<String, Object>>) res.get("questions");
        assertEquals(4, questions.size());
        questions.forEach(q -> {
            assertFalse(q.containsKey("correctIndex"));
            assertFalse(q.containsKey("explanation"));
        });
        assertEquals(DiagnosticAttempt.STATUS_ISSUED, savedAttempt.getStatus());
        assertTrue(savedAttempt.getQuestionsJson().contains("correctIndex"), "answers must be stored server-side");
    }

    @Test
    @DisplayName("All-correct submission is scored server-side, resolves the weak topic and awards pass points once")
    void submitScoresAndAwardsPoints() {
        service.startReassessment(1L, 5L, null, null);

        Map<String, Object> res = service.submitReassessment(100L, 1L, Map.of(1L, 0, 2L, 1, 3L, 2, 4L, 3));

        assertEquals(100.0, res.get("scorePercentage"));
        assertEquals(true, res.get("mastered"));
        assertEquals(50, res.get("pointsEarned"));
        assertEquals(150, res.get("newTotalPoints"));
        assertTrue(weakTopic.getIsResolved());
        assertEquals(100.0, weakTopic.getMasteryScore());

        ArgumentCaptor<AdvisoryPointsLedger> ledger = ArgumentCaptor.forClass(AdvisoryPointsLedger.class);
        verify(pointsLedgerRepository).save(ledger.capture());
        assertEquals(50, ledger.getValue().getPointsDelta());
        assertEquals("ATTEMPT-100", ledger.getValue().getReferenceId());
    }

    @Test
    @DisplayName("An attempt cannot be submitted twice")
    void doubleSubmitRejected() {
        service.startReassessment(1L, 5L, null, null);
        service.submitReassessment(100L, 1L, Map.of(1L, 0));

        assertThrows(IllegalStateException.class, () -> service.submitReassessment(100L, 1L, Map.of(1L, 0)));
    }

    @Test
    @DisplayName("No points are paid when the score does not beat the previous best, and mastery never drops")
    void noImprovementNoPoints() {
        service.startReassessment(1L, 5L, null, null);

        Map<String, Object> res = service.submitReassessment(100L, 1L, Map.of(1L, 3, 2L, 3)); // 0 correct

        assertEquals(0.0, res.get("scorePercentage"));
        assertEquals(0, res.get("pointsEarned"));
        assertEquals(40.0, weakTopic.getMasteryScore(), "mastery only ratchets upward");
        assertFalse(weakTopic.getIsResolved());
        verify(pointsLedgerRepository, never()).save(any());
    }

    @Test
    @DisplayName("Previous best attempt raises the baseline so failing then passing cannot farm points")
    void baselineUsesBestPriorAttempt() {
        when(attemptRepository.findBestReassessmentScoreForWeakTopic(1L, 5L)).thenReturn(75.0);

        Map<String, Object> res = service.startReassessment(1L, 5L, null, null);

        assertEquals(75.0, res.get("preScore"));
    }

    @Test
    @DisplayName("A student cannot start a re-assessment on another student's weak topic")
    void otherStudentsWeakTopicDenied() {
        StudentProfile other = StudentProfile.builder().id(2L).build();
        when(studentProfileRepository.findById(2L)).thenReturn(Optional.of(other));

        assertThrows(AccessDeniedException.class, () -> service.startReassessment(2L, 5L, null, null));
    }

    @Test
    @DisplayName("Partial improvement below the threshold earns half a point per percentage point")
    void partialImprovementPoints() {
        service.startReassessment(1L, 5L, null, null);

        Map<String, Object> res = service.submitReassessment(100L, 1L, Map.of(1L, 0, 2L, 1)); // 2/4 = 50%

        assertEquals(50.0, res.get("scorePercentage"));
        assertEquals(false, res.get("mastered"));
        assertEquals(5, res.get("pointsEarned")); // (50 - 40) * 0.5
    }
}
