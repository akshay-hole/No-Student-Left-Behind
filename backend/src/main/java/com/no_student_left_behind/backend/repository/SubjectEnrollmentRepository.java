package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.SubjectEnrollment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubjectEnrollmentRepository extends JpaRepository<SubjectEnrollment, Long> {
    List<SubjectEnrollment> findByStudentProfileId(Long studentProfileId);
    List<SubjectEnrollment> findBySubjectId(Long subjectId);
    Optional<SubjectEnrollment> findByStudentProfileIdAndSubjectId(Long studentProfileId, Long subjectId);

    @Query("SELECT se FROM SubjectEnrollment se JOIN FETCH se.subject s LEFT JOIN FETCH s.semester sem WHERE se.studentProfile.id = :studentProfileId")
    List<SubjectEnrollment> findByStudentProfileIdWithSubjectAndSemester(@Param("studentProfileId") Long studentProfileId);

    @Query("SELECT se FROM SubjectEnrollment se JOIN FETCH se.subject s LEFT JOIN FETCH s.semester sem WHERE se.studentProfile.id = :studentProfileId AND sem.semesterNumber = :semesterNumber")
    List<SubjectEnrollment> findByStudentProfileIdAndSemesterNumberWithSubject(@Param("studentProfileId") Long studentProfileId, @Param("semesterNumber") Integer semesterNumber);
}
