package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.StudentWeakTopic;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentWeakTopicRepository extends JpaRepository<StudentWeakTopic, Long> {
    List<StudentWeakTopic> findByStudentProfileId(Long studentProfileId);
    List<StudentWeakTopic> findByStudentProfileIdAndIsResolvedFalse(Long studentProfileId);
    long countByStudentProfileIdAndIsResolvedFalse(Long studentProfileId);
    List<StudentWeakTopic> findByStudentProfileIdAndSeverity(Long studentProfileId, String severity);
    Optional<StudentWeakTopic> findByStudentProfileIdAndTopicId(Long studentProfileId, Long topicId);
}
