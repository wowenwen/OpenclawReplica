package ai.openclaw.security;

import ai.openclaw.config.OpenClawConfig;
import com.google.inject.Inject;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Default implementation of SecurityManager.
 * 
 * Provides JWT-based authentication and basic authorization.
 */
public class DefaultSecurityManager implements SecurityManager {
    
    private static final Logger LOG = LoggerFactory.getLogger(DefaultSecurityManager.class);
    
    private final OpenClawConfig config;
    private final SecretKey secretKey;
    private final Set<String> invalidatedTokens = ConcurrentHashMap.newKeySet();
    private final Map<String, Set<String>> userPermissions = new ConcurrentHashMap<>();
    
    @Inject
    public DefaultSecurityManager(OpenClawConfig config) {
        this.config = config;
        
        // Generate or use configured secret key
        String secret = config.getGatewayToken();
        if (secret == null || secret.isEmpty()) {
            secret = "openclaw-default-secret-key-change-in-production";
        }
        
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        
        LOG.info("Security manager initialized");
    }
    
    @Override
    public boolean validateToken(String token) {
        if (token == null || token.isEmpty()) {
            return false;
        }
        
        // Check if token was invalidated
        if (invalidatedTokens.contains(token)) {
            LOG.debug("Token was invalidated");
            return false;
        }
        
        // If no authentication required, accept any token
        if (!config.isAuthenticationRequired()) {
            return true;
        }
        
        // Check if it's the gateway token
        if (token.equals(config.getGatewayToken())) {
            return true;
        }
        
        try {
            Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token);
            return true;
        } catch (JwtException e) {
            LOG.debug("Token validation failed: {}", e.getMessage());
            return false;
        }
    }
    
    @Override
    public String generateToken(String userId) {
        return generateToken(userId, config.getSessionTimeout());
    }
    
    @Override
    public String generateToken(String userId, long expirationMillis) {
        long now = System.currentTimeMillis();
        
        String token = Jwts.builder()
            .subject(userId)
            .issuedAt(new java.util.Date(now))
            .expiration(new java.util.Date(now + expirationMillis))
            .claim("type", "access")
            .signWith(secretKey)
            .compact();
        
        LOG.debug("Generated token for user: {}", userId);
        return token;
    }
    
    @Override
    public String getUserIdFromToken(String token) {
        try {
            Claims claims = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
            
            return claims.getSubject();
        } catch (JwtException e) {
            LOG.debug("Failed to extract user ID from token: {}", e.getMessage());
            return null;
        }
    }
    
    @Override
    public void invalidateToken(String token) {
        invalidatedTokens.add(token);
        LOG.debug("Token invalidated");
        
        // Clean up old invalidated tokens periodically
        if (invalidatedTokens.size() > 10000) {
            LOG.info("Cleaning up invalidated tokens cache");
            invalidatedTokens.clear();
        }
    }
    
    @Override
    public boolean hasPermission(String userId, String permission) {
        Set<String> permissions = userPermissions.get(userId);
        if (permissions == null) {
            // Default: all authenticated users have basic permissions
            return true;
        }
        return permissions.contains(permission) || permissions.contains("*");
    }
    
    @Override
    public String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }
    
    @Override
    public boolean verifyPassword(String password, String hash) {
        String computedHash = hashPassword(password);
        return MessageDigest.isEqual(
            computedHash.getBytes(StandardCharsets.UTF_8),
            hash.getBytes(StandardCharsets.UTF_8)
        );
    }
    
    /**
     * Grant a permission to a user.
     */
    public void grantPermission(String userId, String permission) {
        userPermissions.computeIfAbsent(userId, k -> ConcurrentHashMap.newKeySet())
            .add(permission);
        LOG.debug("Granted permission {} to user {}", permission, userId);
    }
    
    /**
     * Revoke a permission from a user.
     */
    public void revokePermission(String userId, String permission) {
        Set<String> permissions = userPermissions.get(userId);
        if (permissions != null) {
            permissions.remove(permission);
        }
        LOG.debug("Revoked permission {} from user {}", permission, userId);
    }
}
