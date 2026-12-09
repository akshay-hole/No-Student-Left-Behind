package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.MentorshipNote;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MentorshipNoteRepository extends JpaRepository<MentorshipNote, Long> {

    @EntityGraph(attributePaths = "author")
    List<MentorshipNote> findByStudentProfileIdOrderByCreatedAtDesc(Long studentProfileId);
}
