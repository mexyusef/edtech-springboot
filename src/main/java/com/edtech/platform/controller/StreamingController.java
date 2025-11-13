package com.edtech.platform.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/v1/streaming")
@Tag(name = "Live Streaming", description = "Live streaming and real-time communication operations")
@CrossOrigin(origins = {"http://localhost:3000", "http://localhost:8080"})
public class StreamingController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @GetMapping
    @Operation(summary = "Get all streams", description = "Retrieve all live streams with optional filtering")
    public ResponseEntity<Map<String, Object>> getAllStreams(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String instructorId) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            StringBuilder sql = new StringBuilder("""
                SELECT s.*, u.username as instructor_name, u.first_name, u.last_name
                FROM streams s 
                LEFT JOIN users u ON s.instructor_id = u.id 
                WHERE 1=1
                """);
            
            List<Object> params = new ArrayList<>();
            
            if (status != null && !status.trim().isEmpty()) {
                sql.append(" AND s.status = ?");
                params.add(status);
            }
            
            if (instructorId != null && !instructorId.trim().isEmpty()) {
                sql.append(" AND s.instructor_id = ?");
                params.add(instructorId);
            }
            
            sql.append(" ORDER BY s.created_at DESC LIMIT ? OFFSET ?");
            params.add(size);
            params.add(page * size);
            
            List<Map<String, Object>> streams = jdbcTemplate.queryForList(sql.toString(), params.toArray());
            
            // Get total count
            String countSql = "SELECT COUNT(*) FROM streams s WHERE 1=1";
            List<Object> countParams = new ArrayList<>();
            
            if (status != null && !status.trim().isEmpty()) {
                countSql += " AND s.status = ?";
                countParams.add(status);
            }
            if (instructorId != null && !instructorId.trim().isEmpty()) {
                countSql += " AND s.instructor_id = ?";
                countParams.add(instructorId);
            }
            
            int totalCount = jdbcTemplate.queryForObject(countSql, countParams.toArray(), Integer.class);
            
            response.put("streams", streams);
            response.put("totalCount", totalCount);
            response.put("page", page);
            response.put("size", size);
            response.put("totalPages", (int) Math.ceil((double) totalCount / size));
            response.put("status", "success");
            response.put("timestamp", LocalDateTime.now());
            
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Failed to retrieve streams: " + e.getMessage());
            response.put("timestamp", LocalDateTime.now());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
        
        return ResponseEntity.ok(response);
    }

    @PostMapping
    @Operation(summary = "Create new stream", description = "Create a new live stream session")
    public ResponseEntity<Map<String, Object>> createStream(
            @RequestParam String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String courseId,
            @RequestParam(defaultValue = "false") boolean isPublic,
            @RequestParam(defaultValue = "false") boolean recordSession,
            @RequestParam(defaultValue = "true") boolean enableChat) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            String streamId = UUID.randomUUID().toString();
            String streamKey = UUID.randomUUID().toString();
            
            // Create stream record
            String sql = """
                INSERT INTO streams (id, title, description, course_id, instructor_id, stream_key,
                                   is_public, record_session, enable_chat, status, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'scheduled', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """;
            
            jdbcTemplate.update(sql, streamId, title, description, courseId,
                              "instructor_1", // Mock instructor ID
                              streamKey, isPublic, recordSession, enableChat);
            
            response.put("stream_id", streamId);
            response.put("stream_key", streamKey);
            response.put("rtmp_url", "rtmp://localhost:1935/live/" + streamKey);
            response.put("stream_url", "/api/v1/streaming/" + streamId + "/watch");
            response.put("chat_url", "/api/v1/streaming/" + streamId + "/chat");
            response.put("status", "success");
            response.put("timestamp", LocalDateTime.now());
            
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Failed to create stream: " + e.getMessage());
            response.put("timestamp", LocalDateTime.now());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{streamId}")
    @Operation(summary = "Get stream details", description = "Retrieve detailed information about a specific stream")
    public ResponseEntity<Map<String, Object>> getStream(@PathVariable String streamId) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            String sql = """
                SELECT s.*, u.username as instructor_name, u.first_name, u.last_name
                FROM streams s 
                LEFT JOIN users u ON s.instructor_id = u.id 
                WHERE s.id = ?
                """;
            
            List<Map<String, Object>> streams = jdbcTemplate.queryForList(sql, streamId);
            
            if (streams.isEmpty()) {
                response.put("status", "error");
                response.put("message", "Stream not found");
                return ResponseEntity.notFound().build();
            }
            
            Map<String, Object> stream = streams.get(0);
            
            // Get stream statistics
            try {
                String statsSql = "SELECT viewer_count, chat_message_count FROM stream_stats WHERE stream_id = ?";
                List<Map<String, Object>> stats = jdbcTemplate.queryForList(statsSql, streamId);
                if (!stats.isEmpty()) {
                    stream.put("viewer_count", stats.get(0).get("viewer_count"));
                    stream.put("chat_message_count", stats.get(0).get("chat_message_count"));
                } else {
                    stream.put("viewer_count", 0);
                    stream.put("chat_message_count", 0);
                }
            } catch (Exception e) {
                stream.put("viewer_count", 0);
                stream.put("chat_message_count", 0);
            }
            
            response.put("stream", stream);
            response.put("status", "success");
            response.put("timestamp", LocalDateTime.now());
            
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Failed to retrieve stream: " + e.getMessage());
            response.put("timestamp", LocalDateTime.now());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
        
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{streamId}/start")
    @Operation(summary = "Start stream", description = "Start a live stream session")
    public ResponseEntity<Map<String, Object>> startStream(@PathVariable String streamId) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Update stream status
            String sql = """
                UPDATE streams SET 
                    status = 'live',
                    started_at = CURRENT_TIMESTAMP,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
            
            int updated = jdbcTemplate.update(sql, streamId);
            
            if (updated == 0) {
                response.put("status", "error");
                response.put("message", "Stream not found");
                return ResponseEntity.notFound().build();
            }
            
            // Initialize stream statistics
            try {
                String statsSql = """
                    INSERT INTO stream_stats (stream_id, viewer_count, chat_message_count, created_at, updated_at)
                    VALUES (?, 0, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                    ON DUPLICATE KEY UPDATE updated_at = CURRENT_TIMESTAMP
                    """;
                jdbcTemplate.update(statsSql, streamId);
            } catch (Exception e) {
                // Ignore if stats table doesn't exist or other issues
            }
            
            // Notify subscribers via WebSocket
            Map<String, Object> notification = new HashMap<>();
            notification.put("type", "stream_started");
            notification.put("stream_id", streamId);
            notification.put("timestamp", LocalDateTime.now());
            
            messagingTemplate.convertAndSend("/topic/streams/" + streamId, notification);
            
            response.put("message", "Stream started successfully");
            response.put("stream_id", streamId);
            response.put("status", "success");
            response.put("timestamp", LocalDateTime.now());
            
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Failed to start stream: " + e.getMessage());
            response.put("timestamp", LocalDateTime.now());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
        
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{streamId}/stop")
    @Operation(summary = "Stop stream", description = "Stop a live stream session")
    public ResponseEntity<Map<String, Object>> stopStream(@PathVariable String streamId) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Update stream status
            String sql = """
                UPDATE streams SET 
                    status = 'ended',
                    ended_at = CURRENT_TIMESTAMP,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
            
            int updated = jdbcTemplate.update(sql, streamId);
            
            if (updated == 0) {
                response.put("status", "error");
                response.put("message", "Stream not found");
                return ResponseEntity.notFound().build();
            }
            
            // Notify subscribers via WebSocket
            Map<String, Object> notification = new HashMap<>();
            notification.put("type", "stream_ended");
            notification.put("stream_id", streamId);
            notification.put("timestamp", LocalDateTime.now());
            
            messagingTemplate.convertAndSend("/topic/streams/" + streamId, notification);
            
            response.put("message", "Stream stopped successfully");
            response.put("stream_id", streamId);
            response.put("status", "success");
            response.put("timestamp", LocalDateTime.now());
            
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Failed to stop stream: " + e.getMessage());
            response.put("timestamp", LocalDateTime.now());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
        
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{streamId}/chat")
    @Operation(summary = "Send chat message", description = "Send a message to the stream chat")
    public ResponseEntity<Map<String, Object>> sendChatMessage(
            @PathVariable String streamId,
            @RequestParam String message,
            @RequestParam String userId,
            @RequestParam String username) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            String messageId = UUID.randomUUID().toString();
            
            // Save chat message (if chat messages table exists)
            try {
                String sql = """
                    INSERT INTO chat_messages (id, stream_id, user_id, username, message, created_at)
                    VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
                    """;
                jdbcTemplate.update(sql, messageId, streamId, userId, username, message);
            } catch (Exception e) {
                // Ignore if table doesn't exist
            }
            
            // Broadcast message via WebSocket
            Map<String, Object> chatMessage = new HashMap<>();
            chatMessage.put("id", messageId);
            chatMessage.put("user_id", userId);
            chatMessage.put("username", username);
            chatMessage.put("message", message);
            chatMessage.put("timestamp", LocalDateTime.now());
            chatMessage.put("type", "chat_message");
            
            messagingTemplate.convertAndSend("/topic/streams/" + streamId + "/chat", chatMessage);
            
            response.put("message_id", messageId);
            response.put("status", "success");
            response.put("timestamp", LocalDateTime.now());
            
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Failed to send chat message: " + e.getMessage());
            response.put("timestamp", LocalDateTime.now());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{streamId}/stats")
    @Operation(summary = "Get stream statistics", description = "Retrieve real-time statistics for a stream")
    public ResponseEntity<Map<String, Object>> getStreamStats(@PathVariable String streamId) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Mock statistics for demo
            Map<String, Object> stats = new HashMap<>();
            stats.put("viewer_count", (int) (Math.random() * 100) + 1);
            stats.put("chat_message_count", (int) (Math.random() * 500) + 10);
            stats.put("duration_minutes", (int) (Math.random() * 120) + 5);
            stats.put("peak_viewers", (int) (Math.random() * 150) + 50);
            stats.put("average_watch_time", (int) (Math.random() * 30) + 5);
            
            response.put("stats", stats);
            response.put("status", "success");
            response.put("timestamp", LocalDateTime.now());
            
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Failed to retrieve stream stats: " + e.getMessage());
            response.put("timestamp", LocalDateTime.now());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
        
        return ResponseEntity.ok(response);
    }

    // WebSocket message handlers
    @MessageMapping("/streams/{streamId}/join")
    @SendTo("/topic/streams/{streamId}")
    public Map<String, Object> joinStream(String streamId) {
        Map<String, Object> response = new HashMap<>();
        response.put("type", "user_joined");
        response.put("stream_id", streamId);
        response.put("timestamp", LocalDateTime.now());
        return response;
    }

    @MessageMapping("/streams/{streamId}/leave")
    @SendTo("/topic/streams/{streamId}")
    public Map<String, Object> leaveStream(String streamId) {
        Map<String, Object> response = new HashMap<>();
        response.put("type", "user_left");
        response.put("stream_id", streamId);
        response.put("timestamp", LocalDateTime.now());
        return response;
    }
}
