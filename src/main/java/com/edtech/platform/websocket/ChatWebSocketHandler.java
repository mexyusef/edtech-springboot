package com.edtech.platform.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket handler for live streaming chat functionality
 * Manages real-time chat messages, user presence, and stream interactions
 */
@Component
public class ChatWebSocketHandler implements WebSocketHandler {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();
    
    // Store active WebSocket sessions by stream ID
    private final Map<String, Set<WebSocketSession>> streamSessions = new ConcurrentHashMap<>();
    
    // Store session metadata
    private final Map<String, SessionInfo> sessionInfo = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String streamId = extractStreamId(session);
        if (streamId == null) {
            session.close(CloseStatus.BAD_DATA.withReason("Stream ID required"));
            return;
        }

        // Add session to stream group
        streamSessions.computeIfAbsent(streamId, k -> ConcurrentHashMap.newKeySet()).add(session);
        
        // Store session info
        SessionInfo info = new SessionInfo();
        info.streamId = streamId;
        info.userId = extractUserId(session);
        info.username = extractUsername(session);
        info.joinedAt = LocalDateTime.now();
        sessionInfo.put(session.getId(), info);

        // Send welcome message
        Map<String, Object> welcomeMessage = new HashMap<>();
        welcomeMessage.put("type", "system");
        welcomeMessage.put("message", "Connected to live chat");
        welcomeMessage.put("timestamp", LocalDateTime.now().toString());
        sendMessage(session, welcomeMessage);

        // Send recent chat messages
        sendRecentMessages(session, streamId);

        // Update viewer count
        updateViewerCount(streamId);

        System.out.println("WebSocket connection established for stream: " + streamId);
    }

    @Override
    public void handleMessage(WebSocketSession session, WebSocketMessage<?> message) throws Exception {
        if (!(message instanceof TextMessage)) {
            return;
        }

        String payload = ((TextMessage) message).getPayload();
        
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> messageData = objectMapper.readValue(payload, Map.class);
            String messageType = (String) messageData.get("type");

            switch (messageType) {
                case "chat_message":
                    handleChatMessage(session, messageData);
                    break;
                case "stream_control":
                    handleStreamControl(session, messageData);
                    break;
                case "ping":
                    handlePing(session);
                    break;
                default:
                    sendError(session, "Unknown message type: " + messageType);
            }
        } catch (Exception e) {
            sendError(session, "Invalid message format: " + e.getMessage());
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        System.err.println("WebSocket transport error for session " + session.getId() + ": " + exception.getMessage());
        cleanupSession(session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus closeStatus) throws Exception {
        System.out.println("WebSocket connection closed for session " + session.getId() + ": " + closeStatus);
        cleanupSession(session);
    }

    @Override
    public boolean supportsPartialMessages() {
        return false;
    }

    private void handleChatMessage(WebSocketSession session, Map<String, Object> messageData) {
        SessionInfo info = sessionInfo.get(session.getId());
        if (info == null || info.userId == null) {
            sendError(session, "Authentication required for chat");
            return;
        }

        String message = (String) messageData.get("message");
        if (message == null || message.trim().isEmpty()) {
            return;
        }

        try {
            // Save chat message to database
            String messageId = UUID.randomUUID().toString();
            String sql = """
                INSERT INTO chat_messages (id, stream_id, user_id, username, message, created_at)
                VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
                """;
            
            jdbcTemplate.update(sql, messageId, info.streamId, info.userId, info.username, message.trim());

            // Update stream chat count
            String updateSql = "UPDATE streams SET chat_messages_count = chat_messages_count + 1 WHERE id = ?";
            jdbcTemplate.update(updateSql, info.streamId);

            // Broadcast message to all viewers
            Map<String, Object> chatMessage = new HashMap<>();
            chatMessage.put("type", "chat_message");
            chatMessage.put("id", messageId);
            chatMessage.put("user", info.username);
            chatMessage.put("message", message.trim());
            chatMessage.put("timestamp", LocalDateTime.now().toString());
            chatMessage.put("is_instructor", isInstructor(info.userId, info.streamId));

            broadcastToStream(info.streamId, chatMessage);

        } catch (Exception e) {
            sendError(session, "Failed to send message: " + e.getMessage());
        }
    }

    private void handleStreamControl(WebSocketSession session, Map<String, Object> messageData) {
        SessionInfo info = sessionInfo.get(session.getId());
        if (info == null || !isInstructor(info.userId, info.streamId)) {
            sendError(session, "Only instructors can control streams");
            return;
        }

        String action = (String) messageData.get("action");
        
        try {
            switch (action) {
                case "start":
                    startStream(info.streamId);
                    break;
                case "stop":
                    stopStream(info.streamId);
                    break;
                default:
                    sendError(session, "Unknown stream control action: " + action);
            }
        } catch (Exception e) {
            sendError(session, "Stream control failed: " + e.getMessage());
        }
    }

    private void handlePing(WebSocketSession session) {
        Map<String, Object> pongMessage = new HashMap<>();
        pongMessage.put("type", "pong");
        pongMessage.put("timestamp", LocalDateTime.now().toString());
        sendMessage(session, pongMessage);
    }

    private void sendRecentMessages(WebSocketSession session, String streamId) {
        try {
            String sql = """
                SELECT cm.*, u.username, u.first_name, u.last_name
                FROM chat_messages cm
                LEFT JOIN users u ON cm.user_id = u.id
                WHERE cm.stream_id = ? AND cm.is_deleted = false
                ORDER BY cm.created_at DESC
                LIMIT 50
                """;
            
            List<Map<String, Object>> messages = jdbcTemplate.queryForList(sql, streamId);
            Collections.reverse(messages); // Show oldest first

            for (Map<String, Object> msg : messages) {
                Map<String, Object> chatMessage = new HashMap<>();
                chatMessage.put("type", "chat_message");
                chatMessage.put("id", msg.get("id"));
                chatMessage.put("user", msg.get("username"));
                chatMessage.put("message", msg.get("message"));
                chatMessage.put("timestamp", msg.get("created_at").toString());
                chatMessage.put("is_instructor", isInstructor((String) msg.get("user_id"), streamId));
                
                sendMessage(session, chatMessage);
            }
        } catch (Exception e) {
            System.err.println("Failed to send recent messages: " + e.getMessage());
        }
    }

    private void startStream(String streamId) {
        try {
            String sql = """
                UPDATE streams SET 
                    status = 'LIVE',
                    actual_start = CURRENT_TIMESTAMP,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
            
            jdbcTemplate.update(sql, streamId);

            // Broadcast stream start notification
            Map<String, Object> notification = new HashMap<>();
            notification.put("type", "stream_update");
            notification.put("status", "LIVE");
            notification.put("message", "Stream has started");
            notification.put("timestamp", LocalDateTime.now().toString());

            broadcastToStream(streamId, notification);
        } catch (Exception e) {
            System.err.println("Failed to start stream: " + e.getMessage());
        }
    }

    private void stopStream(String streamId) {
        try {
            String sql = """
                UPDATE streams SET 
                    status = 'ENDED',
                    actual_end = CURRENT_TIMESTAMP,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
            
            jdbcTemplate.update(sql, streamId);

            // Broadcast stream end notification
            Map<String, Object> notification = new HashMap<>();
            notification.put("type", "stream_update");
            notification.put("status", "ENDED");
            notification.put("message", "Stream has ended");
            notification.put("timestamp", LocalDateTime.now().toString());

            broadcastToStream(streamId, notification);
        } catch (Exception e) {
            System.err.println("Failed to stop stream: " + e.getMessage());
        }
    }

    private void updateViewerCount(String streamId) {
        Set<WebSocketSession> sessions = streamSessions.get(streamId);
        int viewerCount = sessions != null ? sessions.size() : 0;

        // Update database
        try {
            String sql = "UPDATE streams SET total_viewers = ? WHERE id = ?";
            jdbcTemplate.update(sql, viewerCount, streamId);
        } catch (Exception e) {
            System.err.println("Failed to update viewer count: " + e.getMessage());
        }

        // Broadcast viewer count update
        Map<String, Object> update = new HashMap<>();
        update.put("type", "viewer_count");
        update.put("count", viewerCount);
        update.put("timestamp", LocalDateTime.now().toString());

        broadcastToStream(streamId, update);
    }

    private void broadcastToStream(String streamId, Map<String, Object> message) {
        Set<WebSocketSession> sessions = streamSessions.get(streamId);
        if (sessions == null) return;

        sessions.removeIf(session -> !session.isOpen());
        
        for (WebSocketSession session : sessions) {
            sendMessage(session, message);
        }
    }

    private void sendMessage(WebSocketSession session, Map<String, Object> message) {
        if (!session.isOpen()) return;

        try {
            String json = objectMapper.writeValueAsString(message);
            session.sendMessage(new TextMessage(json));
        } catch (IOException e) {
            System.err.println("Failed to send WebSocket message: " + e.getMessage());
        }
    }

    private void sendError(WebSocketSession session, String errorMessage) {
        Map<String, Object> error = new HashMap<>();
        error.put("type", "error");
        error.put("message", errorMessage);
        error.put("timestamp", LocalDateTime.now().toString());
        sendMessage(session, error);
    }

    private void cleanupSession(WebSocketSession session) {
        SessionInfo info = sessionInfo.remove(session.getId());
        if (info != null) {
            Set<WebSocketSession> sessions = streamSessions.get(info.streamId);
            if (sessions != null) {
                sessions.remove(session);
                if (sessions.isEmpty()) {
                    streamSessions.remove(info.streamId);
                } else {
                    updateViewerCount(info.streamId);
                }
            }
        }
    }

    private String extractStreamId(WebSocketSession session) {
        String path = session.getUri().getPath();
        String[] parts = path.split("/");
        return parts.length > 0 ? parts[parts.length - 1] : null;
    }

    private String extractUserId(WebSocketSession session) {
        // In production, extract from JWT token in query params or headers
        return "mock_user_" + session.getId().substring(0, 8);
    }

    private String extractUsername(WebSocketSession session) {
        // In production, extract from JWT token
        return "User_" + session.getId().substring(0, 8);
    }

    private boolean isInstructor(String userId, String streamId) {
        try {
            String sql = "SELECT COUNT(*) FROM streams WHERE id = ? AND instructor_id = ?";
            int count = jdbcTemplate.queryForObject(sql, Integer.class, streamId, userId);
            return count > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private static class SessionInfo {
        String streamId;
        String userId;
        String username;
        LocalDateTime joinedAt;
    }
}
