package com.no_student_left_behind.backend.repository;

import java.util.Collection;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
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
    List<StudentWeakTopic> findByStudentProfileIdAndTopicId(Long studentProfileId, Long topicId);

    @Query("SELECT w FROM StudentWeakTopic w LEFT JOIN FETCH w.subject LEFT JOIN FETCH w.topic WHERE w.studentProfile.id IN :ids")
    List<StudentWeakTopic> findByStudentIdsWithDetails(@Param("ids") Collection<Long> ids);
}
