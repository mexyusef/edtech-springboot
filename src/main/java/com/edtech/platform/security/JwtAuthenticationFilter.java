package com.edtech.platform.security;

import com.edtech.platform.service.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private JwtService jwtService;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");
        final String jwt;
        final String userEmail;

        // Check if Authorization header exists and starts with "Bearer "
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        jwt = authHeader.substring(7);

        try {
            // Validate token structure
            if (!jwtService.validateTokenStructure(jwt)) {
                filterChain.doFilter(request, response);
                return;
            }

            // Check if it's an access token
            if (!jwtService.isAccessToken(jwt)) {
                filterChain.doFilter(request, response);
                return;
            }

            // Extract email from token
            userEmail = jwtService.extractUsername(jwt);

            if (userEmail != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                // Check if token is valid for the user
                if (jwtService.isTokenValid(jwt, userEmail)) {
                    // Extract user information from token
                    String userId = jwtService.extractUserId(jwt);
                    String role = jwtService.extractRole(jwt);

                    // Create authorities list
                    List<SimpleGrantedAuthority> authorities = new ArrayList<>();
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + role));

                    // Add additional authorities based on role
                    if ("INSTRUCTOR".equals(role)) {
                        authorities.add(new SimpleGrantedAuthority("PERMISSION_CREATE_COURSE"));
                        authorities.add(new SimpleGrantedAuthority("PERMISSION_UPLOAD_VIDEO"));
                    }
                    if ("ADMIN".equals(role)) {
                        authorities.add(new SimpleGrantedAuthority("PERMISSION_ADMIN_PANEL"));
                        authorities.add(new SimpleGrantedAuthority("PERMISSION_MANAGE_USERS"));
                    }

                    // Create authentication token
                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                            userId,
                            null,
                            authorities
                    );

                    // Add additional details to the authentication
                    authToken.setDetails(userEmail);

                    // Set the authentication in the security context
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            }
        } catch (Exception e) {
            // Log the exception but don't block the request
            logger.debug("JWT validation failed: " + e.getMessage());
        }

        filterChain.doFilter(request, response);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        // Skip JWT validation for these endpoints
        return path.startsWith("/api/v1/auth/") ||
               path.startsWith("/actuator/") ||
               path.startsWith("/swagger-ui/") ||
               path.startsWith("/api-docs/") ||
               path.startsWith("/h2-console/") ||
               path.startsWith("/ws/") ||
               path.equals("/api/health") ||
               path.equals("/api");
    }
}