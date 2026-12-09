package com.no_student_left_behind.backend;

import com.no_student_left_behind.backend.entity.AssignedMicroTask;
import com.no_student_left_behind.backend.entity.FacultyAssignment;
import com.no_student_left_behind.backend.service.impl.TaskServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.*;

/** Pure unit tests (no database) for what a student may change on their own tasks. */
class TaskSelfServiceRulesTest {

    private static AssignedMicroTask task(String category, String title) {
        return AssignedMicroTask.builder().category(category).title(title).status("PENDING").build();
    }

    @Test
    @DisplayName("Students can complete and reopen their own self-study micro-tasks")
    void selfStudyTaskAllowed() {
        AssignedMicroTask t = task("PRACTICE", "Revise paging");
        assertDoesNotThrow(() -> TaskServiceImpl.enforceStudentSelfServiceRules(t, "COMPLETED"));
        assertDoesNotThrow(() -> TaskServiceImpl.enforceStudentSelfServiceRules(t, "PENDING"));
    }

    @Test
    @DisplayName("Students cannot set arbitrary statuses such as COMPLETED_VERIFIED")
    void arbitraryStatusRejected() {
        assertThrows(AccessDeniedException.class,
                () -> TaskServiceImpl.enforceStudentSelfServiceRules(task("PRACTICE", "x"), "COMPLETED_VERIFIED"));
    }

    @Test
    @DisplayName("Remedial and faculty assignments can only be completed via faculty verification")
    void verifiedAssignmentsRejected() {
        assertThrows(AccessDeniedException.class,
                () -> TaskServiceImpl.enforceStudentSelfServiceRules(task("EXAM_REMEDIAL", "Drill"), "COMPLETED"));
        assertThrows(AccessDeniedException.class,
                () -> TaskServiceImpl.enforceStudentSelfServiceRules(task("ASSIGNMENT", "x"), "COMPLETED"));
        assertThrows(AccessDeniedException.class,
                () -> TaskServiceImpl.enforceStudentSelfServiceRules(
                        task("PRACTICE", "10-Question Remedial Assignment: Operating Systems"), "COMPLETED"));

        AssignedMicroTask facultyTask = task("PRACTICE", "Lab sheet");
        facultyTask.setFacultyAssignment(new FacultyAssignment());
        assertThrows(AccessDeniedException.class,
                () -> TaskServiceImpl.enforceStudentSelfServiceRules(facultyTask, "COMPLETED"));
    }

    @Test
    @DisplayName("Physically verified tasks are locked for students")
    void verifiedTaskLocked() {
        AssignedMicroTask t = task("PRACTICE", "x");
        t.setIsPhysicallyVerified(true);
        assertThrows(AccessDeniedException.class, () -> TaskServiceImpl.enforceStudentSelfServiceRules(t, "PENDING"));
    }
}
