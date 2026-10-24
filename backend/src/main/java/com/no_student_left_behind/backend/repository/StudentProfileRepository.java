package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.StudentProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;

@Repository
public interface StudentProfileRepository extends JpaRepository<StudentProfile, Long> {
    Optional<StudentProfile> findByUserId(Long userId);
    Optional<StudentProfile> findByUserUsername(String username);
    Optional<StudentProfile> findByRollNumber(String rollNumber);
    List<StudentProfile> findByCurrentYearCode(String currentYearCode);
    List<StudentProfile> findByBranch(String branch);
    List<StudentProfile> findByCurrentSemester(Integer currentSemester);
    List<StudentProfile> findByBranchAndCurrentSemester(String branch, Integer currentSemester);
    List<StudentProfile> findByBranchAndCurrentYearCode(String branch, String currentYearCode);

    @Query("SELECT s FROM StudentProfile s JOIN FETCH s.user")
    List<StudentProfile> findAllWithUser();
}
