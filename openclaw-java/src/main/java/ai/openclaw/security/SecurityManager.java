package ai.openclaw.security;

/**
 * Security Manager interface.
 * 
 * Handles authentication, authorization, and security
 * for the OpenClaw gateway.
 */
public interface SecurityManager {
    
    /**
     * Validate an authentication token.
     * 
     * @param token the token to validate
     * @return true if valid
     */
    boolean validateToken(String token);
    
    /**
     * Generate a new authentication token.
     * 
     * @param userId the user ID
     * @return the generated token
     */
    String generateToken(String userId);
    
    /**
     * Generate a token with expiration.
     * 
     * @param userId the user ID
     * @param expirationMillis expiration time in milliseconds
     * @return the generated token
     */
    String generateToken(String userId, long expirationMillis);
    
    /**
     * Extract user ID from a token.
     * 
     * @param token the token
     * @return the user ID, or null if invalid
     */
    String getUserIdFromToken(String token);
    
    /**
     * Invalidate a token.
     * 
     * @param token the token to invalidate
     */
    void invalidateToken(String token);
    
    /**
     * Check if a user has permission for an action.
     * 
     * @param userId the user ID
     * @param permission the permission to check
     * @return true if permitted
     */
    boolean hasPermission(String userId, String permission);
    
    /**
     * Hash a password.
     * 
     * @param password the plain text password
     * @return the hashed password
     */
    String hashPassword(String password);
    
    /**
     * Verify a password against a hash.
     * 
     * @param password the plain text password
     * @param hash the hashed password
     * @return true if match
     */
    boolean verifyPassword(String password, String hash);
}
