package com.no_student_left_behind.backend.repository;

import java.util.Collection;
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
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"studentProfile", "studentProfile.user"})
    List<SubjectEnrollment> findBySubjectId(Long subjectId);
    Optional<SubjectEnrollment> findByStudentProfileIdAndSubjectId(Long studentProfileId, Long subjectId);

    @Query("SELECT se FROM SubjectEnrollment se JOIN FETCH se.subject s LEFT JOIN FETCH s.semester sem WHERE se.studentProfile.id = :studentProfileId")
    List<SubjectEnrollment> findByStudentProfileIdWithSubjectAndSemester(@Param("studentProfileId") Long studentProfileId);

    @Query("SELECT se FROM SubjectEnrollment se JOIN FETCH se.subject s LEFT JOIN FETCH s.semester sem WHERE se.studentProfile.id = :studentProfileId AND sem.semesterNumber = :semesterNumber")
    List<SubjectEnrollment> findByStudentProfileIdAndSemesterNumberWithSubject(@Param("studentProfileId") Long studentProfileId, @Param("semesterNumber") Integer semesterNumber);

    /** Rows of [studentProfileId, average attendance %] over subjects of each student's CURRENT semester. */
    @Query("SELECT se.studentProfile.id, AVG(se.attendancePercentage) FROM SubjectEnrollment se JOIN se.subject s JOIN s.semester sem " +
           "WHERE se.studentProfile.id IN :ids AND se.attendancePercentage IS NOT NULL " +
           "AND sem.semesterNumber = se.studentProfile.currentSemester GROUP BY se.studentProfile.id")
    List<Object[]> averageCurrentSemesterAttendance(@Param("ids") Collection<Long> ids);

    /** Rows of [subjectId, number of the given students enrolled]. */
    @Query("SELECT se.subject.id, COUNT(DISTINCT se.studentProfile.id) FROM SubjectEnrollment se " +
           "WHERE se.studentProfile.id IN :ids AND se.subject.id IN :subjectIds GROUP BY se.subject.id")
    List<Object[]> countEnrolledBySubject(@Param("ids") Collection<Long> ids, @Param("subjectIds") Collection<Long> subjectIds);

    // Materialize required courses on writes. Electives need explicit enrollment.
    @Query("""
            select p, s from StudentProfile p, Subject s
            where lower(trim(s.department)) = lower(trim(p.branch))
              and s.semester.semesterNumber = p.currentSemester
              and s.isActive = true and s.status = 'PUBLISHED'
              and upper(coalesce(s.category, '')) not like '%ELECTIVE%'
              and p.user.isActive = true
              and not exists (select e.id from SubjectEnrollment e where e.studentProfile = p and e.subject = s)
              and lower(trim(p.branch)) = lower(trim(:branch)) and p.currentSemester = :semester
            """)
    List<Object[]> missingRequired(@Param("branch") String branch, @Param("semester") Integer semester);

    default void enrollRequired(String branch, Integer semester) {
        if (branch == null || semester == null) return;
        saveAll(missingRequired(branch, semester).stream().map(pair -> SubjectEnrollment.builder()
                .studentProfile((com.no_student_left_behind.backend.entity.StudentProfile) pair[0])
                .subject((com.no_student_left_behind.backend.entity.Subject) pair[1]).build()).toList());
    }

    @Query("select distinct p.branch, p.currentSemester from StudentProfile p where p.user.isActive = true")
    List<Object[]> activeCohorts();

}
