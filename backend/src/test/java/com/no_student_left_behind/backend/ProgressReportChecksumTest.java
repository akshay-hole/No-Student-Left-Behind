package com.no_student_left_behind.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.no_student_left_behind.backend.service.ProgressReportService;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ProgressReportChecksumTest {

    private final ProgressReportService service = new ProgressReportService(null, null, null, null, new ObjectMapper());

    @Test
    void checksumIsIndependentOfKeyInsertionOrder() {
        Map<String, Object> a = new LinkedHashMap<>();
        a.put("generatedAt", "2026-12-09T10:00:00Z");
        a.put("points", Map.of("currentBalance", 150));
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("points", Map.of("currentBalance", 150));
        b.put("generatedAt", "2026-12-09T10:00:00Z");
        assertEquals(service.checksum(a), service.checksum(b));
        assertEquals(64, service.checksum(a).length());
    }

    @Test
    void checksumChangesWhenContentChanges() {
        Map<String, Object> a = new LinkedHashMap<>(Map.of("cgpa", 8.1));
        Map<String, Object> b = new LinkedHashMap<>(Map.of("cgpa", 9.1));
        assertNotEquals(service.checksum(a), service.checksum(b));
    }
}
