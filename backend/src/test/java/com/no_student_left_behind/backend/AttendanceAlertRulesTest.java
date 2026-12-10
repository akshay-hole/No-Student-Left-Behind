package com.no_student_left_behind.backend;

import com.no_student_left_behind.backend.service.AttendanceAlertRules;
import com.no_student_left_behind.backend.service.AttendanceAlertRules.Alert;
import com.no_student_left_behind.backend.service.AttendanceAlertRules.Level;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Per-subject attendance early-warning rules (FR-FAC-04). Pure, no Spring. */
class AttendanceAlertRulesTest {

    private static final AttendanceAlertRules.Policy P = new AttendanceAlertRules.Policy(75.0, 65.0, 4, 3);

    private static List<Alert> eval(long held, long attended, int streak) {
        return AttendanceAlertRules.evaluate(held, attended, streak, P);
    }

    @Test
    void noAlertsForGoodAttendance() {
        assertEquals(List.of(), eval(20, 18, 0));
        assertNull(AttendanceAlertRules.worst(List.of()));
    }

    @Test
    void percentagesAreNotJudgedTooEarly() {
        // Missed the first 2 of 3 lectures: 33% but only 3 held - no percentage alert yet.
        assertEquals(List.of(), eval(3, 1, 2));
    }

    @Test
    void belowRequirementIsAWarningWithRecoveryPlan() {
        List<Alert> a = eval(20, 14, 0); // 70%
        assertEquals(1, a.size());
        assertEquals(Level.WARNING, a.get(0).level());
        assertEquals("BELOW_THRESHOLD", a.get(0).code());
        assertTrue(a.get(0).text().contains("70.0% attendance (14/20)"), a.get(0).text());
        assertTrue(a.get(0).text().contains("needs 4 consecutive lectures to reach 75%"), a.get(0).text());
    }

    @Test
    void belowCriticalLevelIsCritical() {
        List<Alert> a = eval(20, 12, 0); // 60%
        assertEquals(Level.CRITICAL, AttendanceAlertRules.worst(a));
        assertEquals("BELOW_CRITICAL", a.get(0).code());
    }

    @Test
    void exactlyAtTheLimitIsWatched() {
        List<Alert> a = eval(8, 6, 0); // 75%, cannot miss another
        assertEquals(1, a.size());
        assertEquals(Level.WATCH, a.get(0).level());
        assertEquals("AT_LIMIT", a.get(0).code());
    }

    @Test
    void absenceStreakIsFlaggedEvenWithGoodPercentage() {
        List<Alert> a = eval(40, 36, 3); // 90% but absent the last 3 lectures
        assertEquals(1, a.size());
        assertEquals("ABSENCE_STREAK", a.get(0).code());
        assertEquals(Level.WARNING, a.get(0).level());
    }

    @Test
    void streakAndPercentageCombine() {
        List<Alert> a = eval(10, 6, 4);
        assertEquals(List.of("BELOW_CRITICAL", "ABSENCE_STREAK"), a.stream().map(Alert::code).toList());
        assertEquals(Level.CRITICAL, AttendanceAlertRules.worst(a));
    }

    @Test
    void streakCountsFromTheMostRecentLecture() {
        assertEquals(2, AttendanceAlertRules.absenceStreak(List.of("ABSENT", "ABSENT", "PRESENT", "ABSENT")));
        assertEquals(0, AttendanceAlertRules.absenceStreak(List.of("PRESENT", "ABSENT")));
        assertEquals(0, AttendanceAlertRules.absenceStreak(List.of()));
    }
}
