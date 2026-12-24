package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.ReassessmentRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReassessmentRecordRepository extends JpaRepository<ReassessmentRecord, Long> {
    List<ReassessmentRecord> findByStudentProfileIdOrderByAssessedAtDesc(Long studentProfileId);
    List<ReassessmentRecord> findByStudentProfileIdAndTopicId(Long studentProfileId, Long topicId);
    List<ReassessmentRecord> findBySubjectIdAndStudentProfileIdIn(Long subjectId, List<Long> ids);
}
