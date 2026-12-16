package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.LearningOpportunity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LearningOpportunityRepository extends JpaRepository<LearningOpportunity, Long> {
    List<LearningOpportunity> findByIsActiveTrue();
    List<LearningOpportunity> findByCategoryAndIsActiveTrue(String category);
    List<LearningOpportunity> findByProvider(String provider);

    /** Whole catalogue with subject and topics loaded. */
    @Query("SELECT DISTINCT o FROM LearningOpportunity o LEFT JOIN FETCH o.subject LEFT JOIN FETCH o.topics")
    List<LearningOpportunity> findAllWithDetails();

    /** Active items with subject and topics loaded (student view). */
    @Query("SELECT DISTINCT o FROM LearningOpportunity o LEFT JOIN FETCH o.subject LEFT JOIN FETCH o.topics WHERE o.isActive = true")
    List<LearningOpportunity> findActiveWithDetails();

    @Query("SELECT o FROM LearningOpportunity o LEFT JOIN FETCH o.subject LEFT JOIN FETCH o.topics WHERE o.id = :id")
    Optional<LearningOpportunity> findByIdWithDetails(@Param("id") Long id);
}
