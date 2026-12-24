package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.repository.ExamAssessmentScoreRepository;
import com.no_student_left_behind.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DemoStartupTest {
    @Mock Environment environment;
    @Mock UserRepository users;
    @Mock ExamAssessmentScoreRepository scores;
    @InjectMocks DataInitializerServiceImpl initializer;

    @ParameterizedTest
    @ValueSource(longs = {1, 49, 50})
    void restartingNeverReadsOrChangesScoresWhenUsersExist(long count) {
        ReflectionTestUtils.setField(initializer, "seedEnabled", true);
        when(environment.matchesProfiles("demo")).thenReturn(true);
        when(users.count()).thenReturn(1L);
        lenient().when(scores.count()).thenReturn(count);
        initializer.run();
        verifyNoInteractions(scores);
    }

    @Test
    void flagAloneCannotSeedOutsideDemoProfile() {
        ReflectionTestUtils.setField(initializer, "seedEnabled", true);
        initializer.run();
        verifyNoInteractions(users, scores);
    }
}
