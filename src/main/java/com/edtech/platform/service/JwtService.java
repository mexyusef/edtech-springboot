package com.edtech.platform.service;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

@Service
public class JwtService {

    @Value("${jwt.secret:defaultSecretKeyForEdTechPlatformThatIsAtLeast256BitsLongForHS256Algorithm}")
    private String secret;

    @Value("${jwt.expiration:86400000}") // 24 hours in milliseconds
    private Long jwtExpiration;

    @Value("${jwt.refresh-expiration:604800000}") // 7 days in milliseconds
    private Long refreshExpiration;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private SecretKey getSigningKey() {
        byte[] keyBytes = secret.getBytes();
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public String extractUserId(String token) {
        return extractClaim(token, claims -> claims.get("userId", String.class));
    }

    public String extractRole(String token) {
        return extractClaim(token, claims -> claims.get("role", String.class));
    }

    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public Boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    public String generateToken(String userId, String email, String role) {
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("userId", userId);
        extraClaims.put("role", role);
        extraClaims.put("tokenType", "access");

        return createToken(extraClaims, email, jwtExpiration);
    }

    public String generateRefreshToken(String userId, String email, String role) {
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("userId", userId);
        extraClaims.put("role", role);
        extraClaims.put("tokenType", "refresh");

        return createToken(extraClaims, email, refreshExpiration);
    }

    private String createToken(Map<String, Object> extraClaims, String subject, Long expiration) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expiration);

        return Jwts.builder()
                .claims(extraClaims)
                .subject(subject)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(getSigningKey())
                .compact();
    }

    public Boolean isTokenValid(String token, String email) {
        try {
            final String tokenEmail = extractUsername(token);
            return (tokenEmail.equals(email) && !isTokenExpired(token));
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public Boolean isRefreshToken(String token) {
        try {
            return "refresh".equals(extractClaim(token, claims -> claims.get("tokenType", String.class)));
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public Boolean isAccessToken(String token) {
        try {
            return "access".equals(extractClaim(token, claims -> claims.get("tokenType", String.class)));
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public Boolean validateTokenStructure(String token) {
        try {
            if (token == null || token.trim().isEmpty()) {
                return false;
            }

            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return false;
            }

            // Try to parse the token
            Jwts.parser()
               .verifyWith(getSigningKey())
               .build()
               .parseSignedClaims(token);

            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public Map<String, Object> getTokenInfo(String token) {
        try {
            Claims claims = extractAllClaims(token);
            Map<String, Object> tokenInfo = new HashMap<>();
            tokenInfo.put("userId", claims.get("userId"));
            tokenInfo.put("email", claims.getSubject());
            tokenInfo.put("role", claims.get("role"));
            tokenInfo.put("tokenType", claims.get("tokenType"));
            tokenInfo.put("issuedAt", claims.getIssuedAt());
            tokenInfo.put("expiration", claims.getExpiration());
            tokenInfo.put("isValid", !isTokenExpired(token));

            return tokenInfo;
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }

    public Long getExpirationTime() {
        return jwtExpiration;
    }

    public Long getRefreshExpirationTime() {
        return refreshExpiration;
    }

    // Enhanced authentication methods for unified approach

    public String hashPassword(String password) {
        return passwordEncoder.encode(password);
    }

    public boolean verifyPassword(String plainPassword, String hashedPassword) {
        return passwordEncoder.matches(plainPassword, hashedPassword);
    }

    public boolean validatePasswordRequirements(String password) {
        if (password == null || password.length() < 8) {
            return false;
        }

        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;

        for (char c : password.toCharArray()) {
            if (Character.isUpperCase(c)) hasUpper = true;
            if (Character.isLowerCase(c)) hasLower = true;
            if (Character.isDigit(c)) hasDigit = true;
        }

        return hasUpper && hasLower && hasDigit;
    }

    public Map<String, Object> authenticateUser(Map<String, Object> userData, String password) {
        if (userData == null || password == null) {
            return null;
        }

        String storedPassword = (String) userData.get("password");
        if (storedPassword == null) {
            return null;
        }

        if (verifyPassword(password, storedPassword)) {
            return userData;
        }

        return null;
    }

    public Map<String, Object> createUserTokens(Map<String, Object> userData) {
        String userId = (String) userData.get("id");
        String email = (String) userData.get("email");
        String role = (String) userData.get("role");

        String accessToken = generateToken(userId, email, role);
        String refreshToken = generateRefreshToken(userId, email, role);

        Map<String, Object> tokens = new HashMap<>();
        tokens.put("access_token", accessToken);
        tokens.put("refresh_token", refreshToken);
        tokens.put("token_type", "Bearer");
        tokens.put("expires_in", jwtExpiration / 1000); // Convert to seconds

        return tokens;
    }

    public Map<String, Object> refreshTokens(String refreshToken) {
        Map<String, Object> payload = validateRefreshToken(refreshToken);
        if (payload == null) {
            throw new org.springframework.security.authentication.BadCredentialsException("Invalid refresh token");
        }

        String userId = (String) payload.get("userId");
        String email = (String) payload.get("sub");
        String role = (String) payload.get("role");

        return createUserTokens(Map.of(
            "id", userId,
            "email", email,
            "role", role
        ));
    }

    public Map<String, Object> validateAccessTokenAndGetUser(String token) {
        Map<String, Object> payload = validateAccessToken(token);
        if (payload == null) {
            throw new org.springframework.security.authentication.BadCredentialsException("Invalid or expired access token");
        }

        return Map.of(
            "id", payload.get("userId"),
            "email", payload.get("sub"),
            "role", payload.get("role")
        );
    }

    public Map<String, Object> createAuthResponse(Map<String, Object> userData, String message) {
        Map<String, Object> tokens = createUserTokens(userData);

        // Prepare user data for response
        Map<String, Object> responseUserData = new HashMap<>();
        responseUserData.put("id", userData.get("id"));
        responseUserData.put("email", userData.get("email"));
        responseUserData.put("username", userData.getOrDefault("username", ""));
        responseUserData.put("first_name", userData.getOrDefault("first_name", ""));
        responseUserData.put("last_name", userData.getOrDefault("last_name", ""));
        responseUserData.put("role", userData.get("role"));
        responseUserData.put("is_verified", userData.getOrDefault("is_verified", false));
        responseUserData.put("created_at", userData.get("created_at"));
        responseUserData.put("updated_at", userData.get("updated_at"));

        // Combine tokens and user data
        Map<String, Object> authData = new HashMap<>();
        authData.putAll(tokens);
        authData.put("user", responseUserData);

        return authData;
    }

    public Map<String, Object> validateAccessToken(String token) {
        try {
            if (token == null || token.trim().isEmpty()) {
                return null;
            }

            Claims claims = extractAllClaims(token);

            // Check if it's an access token
            String tokenType = claims.get("tokenType", String.class);
            if (!"access".equals(tokenType)) {
                return null;
            }

            // Check if token is expired
            if (isTokenExpired(token)) {
                return null;
            }

            // Convert Claims to Map
            Map<String, Object> payload = new HashMap<>();
            payload.put("userId", claims.get("userId", String.class));
            payload.put("sub", claims.getSubject());
            payload.put("role", claims.get("role", String.class));
            payload.put("tokenType", claims.get("tokenType", String.class));

            return payload;
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }

    public Map<String, Object> validateRefreshToken(String token) {
        try {
            if (token == null || token.trim().isEmpty()) {
                return null;
            }

            Claims claims = extractAllClaims(token);

            // Check if it's a refresh token
            String tokenType = claims.get("tokenType", String.class);
            if (!"refresh".equals(tokenType)) {
                return null;
            }

            // Check if token is expired
            if (isTokenExpired(token)) {
                return null;
            }

            // Convert Claims to Map
            Map<String, Object> payload = new HashMap<>();
            payload.put("userId", claims.get("userId", String.class));
            payload.put("sub", claims.getSubject());
            payload.put("role", claims.get("role", String.class));
            payload.put("tokenType", claims.get("tokenType", String.class));

            return payload;
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }

    public boolean isAccessTokenValid(String token) {
        try {
            Map<String, Object> payload = validateAccessToken(token);
            return payload != null;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isRefreshTokenValid(String token) {
        try {
            Map<String, Object> payload = validateRefreshToken(token);
            return payload != null;
        } catch (Exception e) {
            return false;
        }
    }
}