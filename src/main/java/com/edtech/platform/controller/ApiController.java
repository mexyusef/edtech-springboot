package com.edtech.platform.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

/**
 * Main API Controller providing system information and health checks
 */
@RestController
@RequestMapping("/api")
@Tag(name = "System", description = "System information and health endpoints")
public class ApiController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Value("${app.name:EdTech Platform}")
    private String appName;

    @Value("${app.version:1.0.0}")
    private String appVersion;

    @Value("${app.description:Complete Learning Management System}")
    private String appDescription;

    @GetMapping
    @Operation(summary = "Get API information", description = "Returns basic API information and available endpoints")
    public ResponseEntity<Map<String, Object>> getApiInfo() {
        Map<String, Object> response = new HashMap<>();
        response.put("message", "EdTech Platform API - Spring Boot Backend");
        response.put("name", appName);
        response.put("version", appVersion);
        response.put("description", appDescription);
        response.put("timestamp", LocalDateTime.now());
        response.put("status", "active");
        
        Map<String, String> endpoints = new HashMap<>();
        endpoints.put("api", "/api");
        endpoints.put("health", "/actuator/health");
        endpoints.put("docs", "/swagger-ui.html");
        endpoints.put("api-docs", "/api-docs");
        endpoints.put("h2-console", "/h2-console");
        endpoints.put("users", "/api/v1/users");
        endpoints.put("courses", "/api/v1/courses");
        endpoints.put("videos", "/api/v1/videos");
        endpoints.put("streaming", "/api/v1/streaming");
        endpoints.put("assignments", "/api/v1/assignments");
        endpoints.put("organizations", "/api/v1/organizations");
        endpoints.put("community", "/api/v1/community");
        endpoints.put("analytics", "/api/v1/analytics");
        
        response.put("endpoints", endpoints);
        response.put("built_with", "Spring Boot 3.2");
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/v1")
    @Operation(summary = "Get API v1 information", description = "Returns API v1 specific information")
    public ResponseEntity<Map<String, Object>> getApiV1Info() {
        Map<String, Object> response = new HashMap<>();
        response.put("version", "1.0.0");
        response.put("message", "EdTech Platform API v1");
        response.put("timestamp", LocalDateTime.now());
        response.put("features", Map.of(
            "authentication", "JWT-based authentication",
            "courses", "Complete course management",
            "videos", "Video learning system",
            "streaming", "Live streaming platform",
            "assignments", "Assignment and assessment system",
            "organizations", "Multi-tenant organizations",
            "community", "Discussion forums",
            "analytics", "Comprehensive analytics"
        ));
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/health")
    @Operation(summary = "Health check", description = "Simple health check endpoint")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "UP");
        response.put("timestamp", LocalDateTime.now());
        response.put("service", appName);
        response.put("version", appVersion);

        // Test database connection
        try {
            int count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES", Integer.class);
            response.put("database", "Connected");
            response.put("tables", count);
        } catch (Exception e) {
            response.put("database", "Error: " + e.getMessage());
        }

        return ResponseEntity.ok(response);
    }

    @PostMapping("/populate-database")
    @Operation(summary = "Populate database with sample data", description = "Creates sample users, categories, and courses")
    public ResponseEntity<Map<String, Object>> populateDatabase() {
        Map<String, Object> response = new HashMap<>();

        try {
            // Create sample users
            String userSql = """
                INSERT INTO users (id, username, email, password, first_name, last_name, role, bio, timezone, language, is_active, is_verified, created_at, updated_at, version)
                VALUES (RANDOM_UUID(), 'instructor1', 'instructor1@techuniversity.edu', '$2a$10$encrypted_password_hash', 'Dr. Sarah', 'Johnson', 'INSTRUCTOR', 'Computer Science Professor with 10+ years experience', 'UTC', 'en', true, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0)
                """;

            jdbcTemplate.update(userSql);

            userSql = """
                INSERT INTO users (id, username, email, password, first_name, last_name, role, bio, timezone, language, is_active, is_verified, created_at, updated_at, version)
                VALUES (RANDOM_UUID(), 'student1', 'student1@example.com', '$2a$10$encrypted_password_hash', 'Alex', 'Thompson', 'STUDENT', 'Enthusiastic learner interested in technology', 'UTC', 'en', true, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0)
                """;

            jdbcTemplate.update(userSql);

            // Create sample categories
            String categorySql = """
                INSERT INTO course_categories (id, name, slug, description, icon, color, is_active, sort_order, created_at, updated_at, version)
                VALUES (RANDOM_UUID(), 'Programming', 'programming', 'Learn programming languages and software development', 'code', '#007bff', true, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0)
                """;

            jdbcTemplate.update(categorySql);

            response.put("status", "success");
            response.put("message", "Sample data created successfully");
            response.put("timestamp", LocalDateTime.now());

        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Failed to populate database: " + e.getMessage());
            response.put("timestamp", LocalDateTime.now());
        }

        return ResponseEntity.ok(response);
    }

    @GetMapping("/database-stats")
    @Operation(summary = "Get database statistics", description = "Returns counts of records in main tables")
    public ResponseEntity<Map<String, Object>> getDatabaseStats() {
        Map<String, Object> response = new HashMap<>();

        try {
            // Count users
            int userCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users", Integer.class);
            response.put("users", userCount);

            // Count categories
            try {
                int categoryCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM course_categories", Integer.class);
                response.put("categories", categoryCount);
            } catch (Exception e) {
                response.put("categories", "Table not found");
            }

            // Count courses
            try {
                int courseCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM courses", Integer.class);
                response.put("courses", courseCount);
            } catch (Exception e) {
                response.put("courses", "Table not found");
            }

            response.put("status", "success");
            response.put("timestamp", LocalDateTime.now());

        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", e.getMessage());
            response.put("timestamp", LocalDateTime.now());
        }

        return ResponseEntity.ok(response);
    }

    @GetMapping("/users")
    @Operation(summary = "List all users", description = "Returns all users in the database")
    public ResponseEntity<Map<String, Object>> getUsers() {
        Map<String, Object> response = new HashMap<>();

        try {
            List<Map<String, Object>> users = jdbcTemplate.queryForList(
                "SELECT id, username, email, first_name, last_name, role, created_at FROM users ORDER BY created_at DESC"
            );

            response.put("users", users);
            response.put("count", users.size());
            response.put("status", "success");
            response.put("timestamp", LocalDateTime.now());

        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", e.getMessage());
            response.put("timestamp", LocalDateTime.now());
        }

        return ResponseEntity.ok(response);
    }
}
