package com.bittercode.service;

import java.io.IOException;
import java.util.Map;

/**
 * SessionManager interface for managing distributed session state using Azure Cache for Redis.
 * This replaces in-memory HTTP session storage to enable stateless, horizontally scalable architecture.
 * 
 * Session data is stored in Redis with configurable TTL (time-to-live) to automatically expire sessions.
 * All session operations are serialized to JSON for storage in Redis.
 */
public interface SessionManager {

    /**
     * Store a session attribute in Redis
     * @param sessionId Unique session identifier (typically from HttpSession.getId())
     * @param key Attribute key
     * @param value Attribute value (will be serialized to JSON)
     */
    void setAttribute(String sessionId, String key, Object value);

    /**
     * Retrieve a session attribute from Redis
     * @param sessionId Unique session identifier
     * @param key Attribute key
     * @param clazz Class type for deserialization
     * @return Deserialized object or null if not found
     */
    <T> T getAttribute(String sessionId, String key, Class<T> clazz);

    /**
     * Retrieve a session attribute as String from Redis
     * @param sessionId Unique session identifier
     * @param key Attribute key
     * @return String value or null if not found
     */
    String getAttributeAsString(String sessionId, String key);

    /**
     * Remove a session attribute from Redis
     * @param sessionId Unique session identifier
     * @param key Attribute key
     */
    void removeAttribute(String sessionId, String key);

    /**
     * Invalidate entire session (remove all attributes)
     * @param sessionId Unique session identifier
     */
    void invalidateSession(String sessionId);

    /**
     * Check if a session attribute exists
     * @param sessionId Unique session identifier
     * @param key Attribute key
     * @return true if attribute exists, false otherwise
     */
    boolean hasAttribute(String sessionId, String key);

    /**
     * Get all session attributes
     * @param sessionId Unique session identifier
     * @return Map of all session attributes
     */
    Map<String, String> getAllAttributes(String sessionId);

    /**
     * Refresh session TTL (extend expiration time)
     * @param sessionId Unique session identifier
     */
    void refreshSession(String sessionId);
}
