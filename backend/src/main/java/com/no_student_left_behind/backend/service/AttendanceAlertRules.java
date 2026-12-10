package com.no_student_left_behind.backend.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pure per-subject attendance early-warning rules (FR-FAC-04). Percentages are only judged once
 * enough lectures have been held, so one missed first lecture never shows up as "0% - critical".
 */
public final class AttendanceAlertRules {

    private AttendanceAlertRules() {}

    /** Ordered from most to least severe. */
    public enum Level { CRITICAL, WARNING, WATCH }

    public record Alert(Level level, String code, String text) {}

    public record Policy(double threshold, double critical, int minSessions, int streakLimit) {}

    /** Consecutive absences counted from the most recent lecture. */
    public static int absenceStreak(List<String> statusesNewestFirst) {
        int n = 0;
        for (String s : statusesNewestFirst) {
            if (!"ABSENT".equals(s)) break;
            n++;
        }
        return n;
    }

    public static List<Alert> evaluate(long held, long attended, int absenceStreak, Policy p) {
        List<Alert> alerts = new ArrayList<>();
        if (held >= p.minSessions() && held > 0) {
            double pct = Math.round(1000.0 * attended / held) / 10.0;
            int needed = AttendanceService.classesNeeded(attended, held, p.threshold());
            String recovery = needed > 0
                    ? String.format(Locale.ENGLISH, "; needs %d consecutive lecture%s to reach %.0f%%", needed, needed == 1 ? "" : "s", p.threshold())
                    : "";
            if (pct < p.critical()) {
                alerts.add(new Alert(Level.CRITICAL, "BELOW_CRITICAL", String.format(Locale.ENGLISH,
                        "%.1f%% attendance (%d/%d), below the %.0f%% critical level%s", pct, attended, held, p.critical(), recovery)));
            } else if (pct < p.threshold()) {
                alerts.add(new Alert(Level.WARNING, "BELOW_THRESHOLD", String.format(Locale.ENGLISH,
                        "%.1f%% attendance (%d/%d), below the %.0f%% requirement%s", pct, attended, held, p.threshold(), recovery)));
            } else if (AttendanceService.classesCanMiss(attended, held, p.threshold()) == 0) {
                alerts.add(new Alert(Level.WATCH, "AT_LIMIT", String.format(Locale.ENGLISH,
                        "%.1f%% attendance (%d/%d): one more absence drops below %.0f%%", pct, attended, held, p.threshold())));
            }
        }
        if (absenceStreak >= p.streakLimit()) {
            alerts.add(new Alert(Level.WARNING, "ABSENCE_STREAK", "Absent for the last " + absenceStreak + " lectures in a row"));
        }
        return alerts;
    }

    /** The most severe level among the alerts, or null when there are none. */
    public static Level worst(List<Alert> alerts) {
        return alerts.stream().map(Alert::level).min(Enum::compareTo).orElse(null);
    }
}
