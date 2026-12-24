package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.AssessmentScheme;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AssessmentSchemeRepository extends JpaRepository<AssessmentScheme, Long> {
    List<AssessmentScheme> findBySubjectId(Long subjectId);
    Optional<AssessmentScheme> findFirstBySubjectIdAndStatusOrderByIdDesc(Long subjectId, String status);

    default AssessmentScheme requirePublished(Long subjectId) {
        return findFirstBySubjectIdAndStatusOrderByIdDesc(subjectId, "PUBLISHED")
                .orElseThrow(() -> new IllegalArgumentException("No published assessment scheme for this subject."));
    }

    @org.springframework.data.jpa.repository.Query("select distinct s from AssessmentScheme s left join fetch s.components where s.subject.id in :ids and s.status = 'PUBLISHED' order by s.id desc")
    List<AssessmentScheme> findPublishedForSubjects(@org.springframework.data.repository.query.Param("ids") java.util.Collection<Long> ids);
}
