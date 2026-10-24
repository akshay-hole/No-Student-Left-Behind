package com.no_student_left_behind.backend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/**
 * Public health check endpoint for container platforms (Render, Koyeb),
 * load balancers, and external uptime pingers (e.g. UptimeRobot).
 */
@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    private final Instant startupTime = Instant.now();

    @GetMapping
    public ResponseEntity<Map<String, Object>> checkHealth() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "no-student-left-behind-backend",
                "uptimeSeconds", Duration.between(startupTime, Instant.now()).getSeconds(),
                "timestamp", Instant.now().toString()
        ));
    }
}
