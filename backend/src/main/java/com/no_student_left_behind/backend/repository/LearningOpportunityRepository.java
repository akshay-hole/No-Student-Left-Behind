package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.LearningOpportunity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LearningOpportunityRepository extends JpaRepository<LearningOpportunity, Long> {
    List<LearningOpportunity> findByIsActiveTrue();
    List<LearningOpportunity> findByCategoryAndIsActiveTrue(String category);
    List<LearningOpportunity> findByProvider(String provider);
}
