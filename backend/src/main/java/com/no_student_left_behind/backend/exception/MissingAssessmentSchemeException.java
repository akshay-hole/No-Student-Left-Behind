package com.no_student_left_behind.backend.exception;

/** Expected when a subject has been allocated before its assessments are configured. */
public class MissingAssessmentSchemeException extends RuntimeException {
    public MissingAssessmentSchemeException() {
        super("No published assessment scheme for this subject.");
    }
}
