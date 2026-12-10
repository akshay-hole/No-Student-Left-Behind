package com.no_student_left_behind.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Attendance for one lecture. The faculty member ticks EITHER the absent students
 * (markingMode = MARK_ABSENT, everyone else is present) OR the present students
 * (markingMode = MARK_PRESENT, everyone else is absent).
 */
@Data
public class AttendanceSaveRequest {

    @NotNull(message = "Subject is required.")
    private Long subjectId;

    /** Division as shown on the class, e.g. "A" / "Div A"; blank or "ALL" for the whole subject. */
    private String division;

    @NotNull(message = "Lecture date is required.")
    private LocalDate sessionDate;

    @NotNull(message = "Lecture number is required.")
    private Integer lectureSlot;

    private String sessionType;

    @Size(max = 255, message = "Topic covered must be at most 255 characters.")
    private String topicCovered;

    @NotBlank(message = "Marking mode is required.")
    private String markingMode;

    /** Students the faculty member ticked: absentees in MARK_ABSENT mode, presentees in MARK_PRESENT mode. */
    private List<Long> markedStudentIds = new ArrayList<>();

    /** Required when an administrator changes attendance that is already locked for faculty. */
    @Size(max = 500, message = "Correction reason must be at most 500 characters.")
    private String correctionReason;
}
