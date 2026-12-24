package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.repository.SubjectEnrollmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Opt-in repair for incomplete rosters created before enrollment was automatic. */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.enrollment.backfill", havingValue = "true")
public class RequiredEnrollmentBackfill implements ApplicationRunner {
    private final SubjectEnrollmentRepository enrollments;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (var cohort : enrollments.activeCohorts()) {
            enrollments.enrollRequired((String) cohort[0], (Integer) cohort[1]);
        }
    }
}
