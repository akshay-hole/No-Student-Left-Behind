package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.AdvisoryPointsLedger;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AdvisoryPointsLedgerRepository extends JpaRepository<AdvisoryPointsLedger, Long> {
    List<AdvisoryPointsLedger> findByStudentProfileIdOrderByRecordedAtDesc(Long studentProfileId);

    org.springframework.data.domain.Page<AdvisoryPointsLedger> findByStudentProfileIdOrderByRecordedAtDescIdDesc(
            Long studentProfileId, org.springframework.data.domain.Pageable pageable);
}
