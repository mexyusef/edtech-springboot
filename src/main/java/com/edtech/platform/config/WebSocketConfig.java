package com.edtech.platform.config;

import com.edtech.platform.websocket.ChatWebSocketHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.*;

/**
 * WebSocket configuration for real-time features
 * Enables both STOMP messaging and raw WebSocket for live streaming, chat, and notifications
 */
@Configuration
@EnableWebSocket
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketConfigurer, WebSocketMessageBrokerConfigurer {

    @Autowired
    private ChatWebSocketHandler chatWebSocketHandler;

    // Raw WebSocket configuration
    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // Register raw WebSocket handlers for live streaming chat
        registry.addHandler(chatWebSocketHandler, "/api/v1/ws/chat/{streamId}")
                .setAllowedOriginPatterns("*");

        registry.addHandler(chatWebSocketHandler, "/api/v1/ws/streaming/{streamId}")
                .setAllowedOriginPatterns("*");
    }

    // STOMP WebSocket configuration
    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // Enable a simple memory-based message broker to carry messages
        // back to the client on destinations prefixed with "/topic"
        config.enableSimpleBroker("/topic", "/queue");

        // Designate the "/app" prefix for messages that are bound
        // for @MessageMapping-annotated methods
        config.setApplicationDestinationPrefixes("/app");

        // Set user destination prefix for private messages
        config.setUserDestinationPrefix("/user");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // Register STOMP endpoints
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*")
                .withSockJS();

        // Register endpoint for live streaming
        registry.addEndpoint("/ws/streaming")
                .setAllowedOriginPatterns("*")
                .withSockJS();

        // Register endpoint for chat
        registry.addEndpoint("/ws/chat")
                .setAllowedOriginPatterns("*")
                .withSockJS();
    }
}
