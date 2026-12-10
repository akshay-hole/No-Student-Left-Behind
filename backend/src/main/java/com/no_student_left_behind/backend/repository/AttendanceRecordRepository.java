package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.AttendanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {

    @Query("SELECT r FROM AttendanceRecord r JOIN FETCH r.studentProfile WHERE r.session.id = :sessionId")
    List<AttendanceRecord> findBySessionIdWithStudent(@Param("sessionId") Long sessionId);

    @Modifying
    @Query("DELETE FROM AttendanceRecord r WHERE r.session.id = :sessionId")
    void deleteBySessionId(@Param("sessionId") Long sessionId);

    /** Rows of [studentProfileId, sessionsHeld, sessionsAttended] for one subject. */
    @Query("SELECT r.studentProfile.id, COUNT(r), SUM(CASE WHEN r.status = 'PRESENT' THEN 1 ELSE 0 END) " +
           "FROM AttendanceRecord r WHERE r.session.subject.id = :subjectId AND r.studentProfile.id IN :studentIds " +
           "GROUP BY r.studentProfile.id")
    List<Object[]> countBySubjectForStudents(@Param("subjectId") Long subjectId, @Param("studentIds") Collection<Long> studentIds);

    @Query("SELECT r FROM AttendanceRecord r JOIN FETCH r.session s JOIN FETCH s.subject " +
           "WHERE r.studentProfile.id = :studentProfileId ORDER BY s.sessionDate DESC, s.lectureSlot DESC")
    List<AttendanceRecord> findByStudentWithSession(@Param("studentProfileId") Long studentProfileId);

    long countByStudentProfileIdAndSessionSubjectId(Long studentProfileId, Long subjectId);

    /** Rows of [studentProfileId, subjectId, sessionsHeld, sessionsAttended] across several subjects. */
    @Query("SELECT r.studentProfile.id, s.subject.id, COUNT(r), SUM(CASE WHEN r.status = 'PRESENT' THEN 1 ELSE 0 END) " +
           "FROM AttendanceRecord r JOIN r.session s WHERE s.subject.id IN :subjectIds " +
           "GROUP BY r.studentProfile.id, s.subject.id")
    List<Object[]> countBySubjects(@Param("subjectIds") Collection<Long> subjectIds);

    /** Rows of [studentProfileId, subjectId, status] since a date, newest lecture first (for absence streaks). */
    @Query("SELECT r.studentProfile.id, s.subject.id, r.status FROM AttendanceRecord r JOIN r.session s " +
           "WHERE s.subject.id IN :subjectIds AND s.sessionDate >= :since " +
           "ORDER BY s.sessionDate DESC, s.lectureSlot DESC, s.id DESC")
    List<Object[]> recentStatusesBySubjects(@Param("subjectIds") Collection<Long> subjectIds, @Param("since") java.time.LocalDate since);

    @Query("SELECT r FROM AttendanceRecord r JOIN FETCH r.session s JOIN FETCH s.subject WHERE r.id = :id")
    java.util.Optional<AttendanceRecord> findByIdWithSession(@Param("id") Long id);
}
