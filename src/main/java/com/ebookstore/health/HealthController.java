package com.ebookstore.health;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

/**
 * Lightweight liveness endpoint at {@code GET /api/health}.
 *
 * <p>Returns HTTP 200 with a JSON payload so that load-balancers, container
 * orchestrators, and human testers can confirm the application is running
 * without depending on Spring Actuator.
 *
 * <p>The richer Actuator health endpoint is available at
 * {@code GET /actuator/health}.
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {

    @GetMapping
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "status",    "UP",
                "service",   "ai-ebookstore",
                "timestamp", Instant.now().toString()
        ));
    }
}
