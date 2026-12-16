package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.AttendanceCorrectionRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceCorrectionRequestRepository extends JpaRepository<AttendanceCorrectionRequest, Long> {

    boolean existsByRecordId(Long recordId);

    /** A student's own requests with the lecture details, newest first. */
    @Query("SELECT c FROM AttendanceCorrectionRequest c JOIN FETCH c.session s JOIN FETCH s.subject "
            + "WHERE c.studentProfile.id = :studentProfileId ORDER BY c.createdAt DESC, c.id DESC")
    List<AttendanceCorrectionRequest> findByStudentWithSession(@Param("studentProfileId") Long studentProfileId);

    /** Requests in a status with everything a reviewer needs, oldest first. */
    @Query("SELECT c FROM AttendanceCorrectionRequest c JOIN FETCH c.record JOIN FETCH c.session s JOIN FETCH s.subject "
            + "JOIN FETCH c.studentProfile p LEFT JOIN FETCH p.user WHERE c.status = :status ORDER BY c.createdAt ASC, c.id ASC")
    List<AttendanceCorrectionRequest> findByStatusWithDetails(@Param("status") String status);

    @Query("SELECT c FROM AttendanceCorrectionRequest c JOIN FETCH c.record JOIN FETCH c.session s JOIN FETCH s.subject "
            + "JOIN FETCH c.studentProfile p LEFT JOIN FETCH p.user WHERE c.id = :id")
    Optional<AttendanceCorrectionRequest> findByIdWithDetails(@Param("id") Long id);

    @Modifying
    @Query("DELETE FROM AttendanceCorrectionRequest c WHERE c.session.id = :sessionId")
    void deleteBySessionId(@Param("sessionId") Long sessionId);
}
