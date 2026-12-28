package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.AssessmentScheme;
import com.no_student_left_behind.backend.exception.MissingAssessmentSchemeException;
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
                .orElseThrow(MissingAssessmentSchemeException::new);
    }

    @org.springframework.data.jpa.repository.Query("select distinct s from AssessmentScheme s left join fetch s.components where s.subject.id in :ids and s.status = 'PUBLISHED' order by s.id desc")
    List<AssessmentScheme> findPublishedForSubjects(@org.springframework.data.repository.query.Param("ids") java.util.Collection<Long> ids);

    @org.springframework.data.jpa.repository.Query("select distinct s.academicYear from AssessmentScheme s where s.subject.id in ?1 and s.academicYear is not null")
    List<String> allocationYears(List<Long> ids);
}
