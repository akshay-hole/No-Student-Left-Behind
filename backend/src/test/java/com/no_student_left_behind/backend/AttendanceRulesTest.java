package com.no_student_left_behind.backend;

import com.no_student_left_behind.backend.entity.AttendanceSession;
import com.no_student_left_behind.backend.service.AttendanceService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AttendanceRulesTest {

    @Test
    void markAbsentModeTicksAreAbsentAndEveryoneElsePresent() {
        Map<Long, String> s = AttendanceService.resolveStatuses(List.of(1L, 2L, 3L, 4L),
                AttendanceSession.MODE_MARK_ABSENT, Set.of(2L, 4L));
        assertEquals(Map.of(1L, "PRESENT", 2L, "ABSENT", 3L, "PRESENT", 4L, "ABSENT"), s);
    }

    @Test
    void markPresentModeTicksArePresentAndEveryoneElseAbsent() {
        Map<Long, String> s = AttendanceService.resolveStatuses(List.of(1L, 2L, 3L),
                AttendanceSession.MODE_MARK_PRESENT, Set.of(3L));
        assertEquals(Map.of(1L, "ABSENT", 2L, "ABSENT", 3L, "PRESENT"), s);
    }

    @Test
    void noTicksMeansAllPresentOrAllAbsentDependingOnMode() {
        assertTrue(AttendanceService.resolveStatuses(List.of(1L, 2L), AttendanceSession.MODE_MARK_ABSENT, Set.of())
                .values().stream().allMatch("PRESENT"::equals));
        assertTrue(AttendanceService.resolveStatuses(List.of(1L, 2L), AttendanceSession.MODE_MARK_PRESENT, Set.of())
                .values().stream().allMatch("ABSENT"::equals));
    }

    @Test
    void divisionNamesAreNormalised() {
        assertEquals("A", AttendanceService.normalizeDivision("Div A"));
        assertEquals("A", AttendanceService.normalizeDivision(" a "));
        assertEquals("B", AttendanceService.normalizeDivision("Division B"));
        assertEquals("C", AttendanceService.normalizeDivision("div. c"));
        assertEquals("ALL", AttendanceService.normalizeDivision(null));
        assertEquals("ALL", AttendanceService.normalizeDivision("  "));
    }

    @Test
    void classesNeededToReachThreshold() {
        assertEquals(10, AttendanceService.classesNeeded(20, 30, 75.0)); // 30/40 = 75%
        assertEquals(0, AttendanceService.classesNeeded(30, 40, 75.0));
        assertEquals(0, AttendanceService.classesNeeded(0, 0, 75.0));
        assertEquals(-1, AttendanceService.classesNeeded(1, 2, 100.0));
    }

    @Test
    void classesThatCanStillBeMissed() {
        assertEquals(8, AttendanceService.classesCanMiss(36, 40, 75.0)); // 36/48 = 75%
        assertEquals(0, AttendanceService.classesCanMiss(30, 40, 75.0));
        assertEquals(0, AttendanceService.classesCanMiss(20, 30, 75.0));
    }
}
