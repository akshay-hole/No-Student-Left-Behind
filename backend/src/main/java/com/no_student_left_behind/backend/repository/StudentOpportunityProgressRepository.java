package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.StudentOpportunityProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentOpportunityProgressRepository extends JpaRepository<StudentOpportunityProgress, Long> {

    @Query("SELECT p FROM StudentOpportunityProgress p JOIN FETCH p.opportunity WHERE p.studentProfile.id = :studentProfileId")
    List<StudentOpportunityProgress> findByStudentProfileIdWithOpportunity(@Param("studentProfileId") Long studentProfileId);

    Optional<StudentOpportunityProgress> findByStudentProfileIdAndOpportunityId(Long studentProfileId, Long opportunityId);

    /** Claims in a status with student, user and opportunity loaded, oldest first. */
    @Query("SELECT p FROM StudentOpportunityProgress p JOIN FETCH p.studentProfile s LEFT JOIN FETCH s.user "
            + "JOIN FETCH p.opportunity WHERE p.status = :status ORDER BY p.submittedAt ASC, p.id ASC")
    List<StudentOpportunityProgress> findByStatusWithDetails(@Param("status") String status);

    @Query("SELECT p FROM StudentOpportunityProgress p JOIN FETCH p.studentProfile s LEFT JOIN FETCH s.user "
            + "JOIN FETCH p.opportunity WHERE p.id = :id")
    Optional<StudentOpportunityProgress> findByIdWithDetails(@Param("id") Long id);

    /** Rows of [opportunityId, status, count]. */
    @Query("SELECT p.opportunity.id, p.status, COUNT(p) FROM StudentOpportunityProgress p GROUP BY p.opportunity.id, p.status")
    List<Object[]> countByOpportunityAndStatus();
}
