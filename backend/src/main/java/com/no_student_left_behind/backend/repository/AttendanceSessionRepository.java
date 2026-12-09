package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.AttendanceSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceSessionRepository extends JpaRepository<AttendanceSession, Long> {

    Optional<AttendanceSession> findBySubjectIdAndDivisionAndSessionDateAndLectureSlot(
            Long subjectId, String division, LocalDate sessionDate, Integer lectureSlot);

    List<AttendanceSession> findTop60BySubjectIdAndDivisionOrderBySessionDateDescLectureSlotDesc(Long subjectId, String division);

    long countBySubjectIdAndDivision(Long subjectId, String division);

    @Query("SELECT s FROM AttendanceSession s JOIN FETCH s.subject WHERE s.id = :id")
    Optional<AttendanceSession> findByIdWithSubject(@Param("id") Long id);
}
