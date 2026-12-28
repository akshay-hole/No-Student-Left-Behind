package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.SyllabusTopic;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SyllabusTopicRepository extends JpaRepository<SyllabusTopic, Long> {
    List<SyllabusTopic> findBySubjectIdInOrderByUnitNumberAsc(List<Long> ids);
    List<SyllabusTopic> findBySubjectId(Long subjectId);
    List<SyllabusTopic> findByPrerequisiteTopicId(Long prerequisiteTopicId);

    @Query("SELECT t FROM SyllabusTopic t LEFT JOIN FETCH t.subject")
    List<SyllabusTopic> findAllWithSubject();
}
