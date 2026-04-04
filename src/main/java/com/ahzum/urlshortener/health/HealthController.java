package com.ahzum.urlshortener.health;

import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    private final JdbcTemplate jdbcTemplate;

    public HealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping({"/health", "/api/v1/health"})
    public HealthResponse health() {
        return new HealthResponse("ok", "url-shortener");
    }

    @GetMapping("/ready")
    public ResponseEntity<ReadinessResponse> ready() {
        try {
            Integer result = jdbcTemplate.queryForObject("select 1", Integer.class);
            if (Integer.valueOf(1).equals(result)) {
                return ResponseEntity.ok(new ReadinessResponse(
                        "ready",
                        "url-shortener",
                        Map.of("database", "up")));
            }
        } catch (DataAccessException ex) {
            return readinessUnavailable();
        }
        return readinessUnavailable();
    }

    private ResponseEntity<ReadinessResponse> readinessUnavailable() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ReadinessResponse(
                        "not_ready",
                        "url-shortener",
                        Map.of("database", "down")));
    }

    public record HealthResponse(String status, String service) {
    }

    public record ReadinessResponse(String status, String service, Map<String, String> checks) {
    }
}
