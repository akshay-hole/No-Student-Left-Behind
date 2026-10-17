package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.Role;
import com.no_student_left_behind.backend.entity.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(RoleName name);
}
