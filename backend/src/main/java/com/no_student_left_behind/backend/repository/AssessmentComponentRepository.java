package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.AssessmentComponent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AssessmentComponentRepository extends JpaRepository<AssessmentComponent, Long> {
    List<AssessmentComponent> findBySchemeIdOrderBySequenceOrderAsc(Long schemeId);
    Optional<AssessmentComponent> findBySchemeIdAndComponentCode(Long schemeId, String componentCode);
}
