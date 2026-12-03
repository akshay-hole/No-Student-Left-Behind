package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.SystemAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SystemAuditLogRepository extends JpaRepository<SystemAuditLog, Long> {
    List<SystemAuditLog> findTop200ByOrderByCreatedAtDesc();
}
