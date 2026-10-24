package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.FacultyProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;

@Repository
public interface FacultyProfileRepository extends JpaRepository<FacultyProfile, Long> {
    Optional<FacultyProfile> findByUserId(Long userId);
    Optional<FacultyProfile> findByUserUsername(String username);
    Optional<FacultyProfile> findByEmployeeCode(String employeeCode);
    List<FacultyProfile> findByDepartment(String department);

    @Query("SELECT f FROM FacultyProfile f JOIN FETCH f.user")
    List<FacultyProfile> findAllWithUser();
}
