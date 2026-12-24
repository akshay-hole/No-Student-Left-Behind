package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.ExamAssessmentScore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExamAssessmentScoreRepository extends JpaRepository<ExamAssessmentScore, Long> {
    List<ExamAssessmentScore> findByStudentProfileId(Long studentProfileId);
    List<ExamAssessmentScore> findBySubjectId(Long subjectId);
    List<ExamAssessmentScore> findByStudentProfileIdAndSubjectId(Long studentProfileId, Long subjectId);
    List<ExamAssessmentScore> findBySubjectIdAndTopicIdAndExamType(Long subjectId, Long topicId, String examType);
    List<ExamAssessmentScore> findBySubjectIdAndExamType(Long subjectId, String examType);
    List<ExamAssessmentScore> findByStudentProfileIdAndSubjectIdAndExamType(Long studentProfileId, Long subjectId, String examType);
    List<ExamAssessmentScore> findBySubjectIdAndStudentProfileIdIn(Long subjectId, java.util.Collection<Long> ids);
}
