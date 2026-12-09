package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.CareerGuidanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CareerGuidanceRecordRepository extends JpaRepository<CareerGuidanceRecord, Long> {
    List<CareerGuidanceRecord> findByStudentProfileIdOrderByUpdatedAtDesc(Long studentProfileId);
    Optional<CareerGuidanceRecord> findFirstByStudentProfileIdOrderByUpdatedAtDesc(Long studentProfileId);

    Optional<CareerGuidanceRecord> findFirstByStudentProfileIdAndTranscriptFingerprintAndRecommendationJsonIsNotNullOrderByUpdatedAtDesc(
            Long studentProfileId, String transcriptFingerprint);
}
