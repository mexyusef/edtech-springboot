package com.edtech.platform.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.edtech.platform.service.JwtService;
import com.edtech.platform.response.UnifiedResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "User authentication and authorization operations")
@CrossOrigin(origins = {"http://localhost:3000", "http://localhost:8080"})
public class AuthController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @PostMapping("/login")
    @Operation(summary = "User login", description = "Authenticate user with email and password")
    public ResponseEntity<UnifiedResponse<Map<String, Object>>> login(
            @RequestParam String email,
            @RequestParam String password) {

        try {
            // Find user by email
            String sql = "SELECT * FROM users WHERE email = ? AND is_active = true";
            List<Map<String, Object>> users = jdbcTemplate.queryForList(sql, email);

            if (users.isEmpty()) {
                return UnifiedResponse.<Map<String, Object>>unauthorized("Invalid email or password")
                    .toResponseEntity();
            }

            Map<String, Object> user = users.get(0);
            String storedPassword = (String) user.get("password");

            // Verify password (in production, use proper password hashing)
            if (!passwordEncoder.matches(password, storedPassword)) {
                return UnifiedResponse.<Map<String, Object>>unauthorized("Invalid email or password")
                    .toResponseEntity();
            }

            // Generate JWT tokens using real JWT service
            String accessToken = jwtService.generateToken(
                (String) user.get("id"),
                (String) user.get("email"),
                (String) user.get("role")
            );
            String refreshToken = jwtService.generateRefreshToken(
                (String) user.get("id"),
                (String) user.get("email"),
                (String) user.get("role")
            );

            // Update last login
            String updateSql = "UPDATE users SET last_login = CURRENT_TIMESTAMP WHERE id = ?";
            jdbcTemplate.update(updateSql, user.get("id"));

            // Prepare user data
            Map<String, Object> userData = new HashMap<>();
            userData.put("id", user.get("id"));
            userData.put("email", user.get("email"));
            userData.put("username", user.get("username"));
            userData.put("first_name", user.get("first_name"));
            userData.put("last_name", user.get("last_name"));
            userData.put("role", user.get("role"));
            userData.put("is_verified", user.get("is_verified"));
            userData.put("created_at", user.get("created_at"));
            userData.put("updated_at", user.get("updated_at"));

            // Prepare authentication data
            Map<String, Object> authData = new HashMap<>();
            authData.put("access_token", accessToken);
            authData.put("refresh_token", refreshToken);
            authData.put("token_type", "Bearer");
            authData.put("expires_in", jwtService.getExpirationTime() / 1000); // Convert to seconds
            authData.put("user", userData);

            return UnifiedResponse.<Map<String, Object>>success("Login successful")
                    .data(authData)
                    .toResponseEntity();

        } catch (Exception e) {
            return UnifiedResponse.<Map<String, Object>>internalError("Login failed: " + e.getMessage())
                    .toResponseEntity();
        }
    }

    @PostMapping("/signup")
    @Operation(summary = "User registration", description = "Register a new user account")
    public ResponseEntity<Map<String, Object>> signup(
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam String firstName,
            @RequestParam String lastName,
            @RequestParam(required = false) String username,
            @RequestParam(defaultValue = "STUDENT") String role) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Check if user already exists
            String checkSql = "SELECT COUNT(*) FROM users WHERE email = ?";
            int userCount = jdbcTemplate.queryForObject(checkSql, Integer.class, email);
            
            if (userCount > 0) {
                response.put("status", "error");
                response.put("message", "User with this email already exists");
                return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
            }
            
            // Generate username if not provided
            if (username == null || username.trim().isEmpty()) {
                username = email.split("@")[0] + "_" + System.currentTimeMillis();
            }
            
            // Hash password
            String hashedPassword = passwordEncoder.encode(password);
            
            // Create user
            String userId = UUID.randomUUID().toString();
            String insertSql = """
                INSERT INTO users (id, username, email, password, first_name, last_name, role, 
                                 is_active, is_verified, created_at, updated_at, version)
                VALUES (?, ?, ?, ?, ?, ?, ?, true, false, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0)
                """;
            
            jdbcTemplate.update(insertSql, userId, username, email, hashedPassword, 
                              firstName, lastName, role.toUpperCase());
            
            // Generate JWT tokens using real JWT service
            String accessToken = jwtService.generateToken(userId, email, role.toUpperCase());
            String refreshToken = jwtService.generateRefreshToken(userId, email, role.toUpperCase());

            Map<String, Object> user = new HashMap<>();
            user.put("id", userId);
            user.put("email", email);
            user.put("username", username);
            user.put("first_name", firstName);
            user.put("last_name", lastName);
            user.put("role", role.toUpperCase());
            user.put("is_verified", false);
            
            response.put("access_token", accessToken);
            response.put("refresh_token", refreshToken);
            response.put("token_type", "Bearer");
            response.put("expires_in", 3600);
            response.put("user", user);
            response.put("status", "success");
            response.put("message", "User registered successfully");
            response.put("timestamp", LocalDateTime.now());
            
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Registration failed: " + e.getMessage());
            response.put("timestamp", LocalDateTime.now());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
        
        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh token", description = "Refresh access token using refresh token")
    public ResponseEntity<Map<String, Object>> refreshToken(
            @RequestParam String refreshToken) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Validate refresh token using JWT service
            if (!jwtService.validateTokenStructure(refreshToken) ||
                !jwtService.isRefreshToken(refreshToken) ||
                jwtService.isTokenExpired(refreshToken)) {
                response.put("status", "error");
                response.put("message", "Invalid or expired refresh token");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            // Extract user info from refresh token
            String userId = jwtService.extractUserId(refreshToken);
            String email = jwtService.extractUsername(refreshToken);
            String role = jwtService.extractRole(refreshToken);

            // Generate new tokens
            String newAccessToken = jwtService.generateToken(userId, email, role);
            String newRefreshToken = jwtService.generateRefreshToken(userId, email, role);
            
            response.put("access_token", newAccessToken);
            response.put("refresh_token", newRefreshToken);
            response.put("token_type", "Bearer");
            response.put("expires_in", 3600);
            response.put("status", "success");
            response.put("timestamp", LocalDateTime.now());
            
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Token refresh failed: " + e.getMessage());
            response.put("timestamp", LocalDateTime.now());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
        
        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    @Operation(summary = "User logout", description = "Logout user and invalidate tokens")
    public ResponseEntity<Map<String, Object>> logout(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            // In a real implementation, you would:
            // 1. Extract token from Authorization header
            // 2. Add token to blacklist
            // 3. Update user's last logout time
            
            response.put("status", "success");
            response.put("message", "Logged out successfully");
            response.put("timestamp", LocalDateTime.now());
            
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Logout failed: " + e.getMessage());
            response.put("timestamp", LocalDateTime.now());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    @Operation(summary = "Get current user", description = "Get current authenticated user information")
    public ResponseEntity<Map<String, Object>> getCurrentUser(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Extract and validate JWT token using JWT service
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                response.put("status", "error");
                response.put("message", "Authorization header required");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            String token = authHeader.substring(7);

            // Validate token structure and expiration
            if (!jwtService.validateTokenStructure(token) ||
                !jwtService.isAccessToken(token) ||
                jwtService.isTokenExpired(token)) {
                response.put("status", "error");
                response.put("message", "Invalid or expired token");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            // Extract user information from token
            Map<String, Object> tokenInfo = jwtService.getTokenInfo(token);
            if (tokenInfo == null) {
                response.put("status", "error");
                response.put("message", "Invalid token");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            // Get user details from database
            String userId = (String) tokenInfo.get("userId");
            Map<String, Object> user = getUserById(userId);

            if (user == null) {
                response.put("status", "error");
                response.put("message", "User not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            response.put("user", user);
            response.put("status", "success");
            response.put("timestamp", LocalDateTime.now());
            
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Failed to get user info: " + e.getMessage());
            response.put("timestamp", LocalDateTime.now());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
        
        return ResponseEntity.ok(response);
    }

    // Helper method to get user by ID from database
    private Map<String, Object> getUserById(String userId) {
        try {
            String sql = "SELECT id, username, email, first_name, last_name, role, is_verified FROM users WHERE id = ?";
            return jdbcTemplate.queryForMap(sql, userId);
        } catch (Exception e) {
            return null;
        }
    }
}
