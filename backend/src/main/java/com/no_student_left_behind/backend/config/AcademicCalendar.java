package com.no_student_left_behind.backend.config;

import java.time.LocalDate;
import java.time.Month;

/** Academic-year helpers. The academic year runs June to May (e.g. June 2026 - May 2027 = "AY 2026-2027"). */
public final class AcademicCalendar {

    private AcademicCalendar() {}

    public static int academicYearStart(LocalDate date) {
        return date.getMonthValue() >= Month.JUNE.getValue() ? date.getYear() : date.getYear() - 1;
    }

    public static String academicYearLabel(LocalDate date) {
        int start = academicYearStart(date);
        return "AY " + start + "-" + (start + 1);
    }
}
