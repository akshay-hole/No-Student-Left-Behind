package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.StudentOpportunityRecommendation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentOpportunityRecommendationRepository extends JpaRepository<StudentOpportunityRecommendation, Long> {
    List<StudentOpportunityRecommendation> findByStudentProfileIdOrderByMatchScoreDesc(Long studentProfileId);
    Optional<StudentOpportunityRecommendation> findByStudentProfileIdAndOpportunityId(Long studentProfileId, Long opportunityId);
}
