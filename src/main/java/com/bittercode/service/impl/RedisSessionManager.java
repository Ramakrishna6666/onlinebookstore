package com.bittercode.service.impl;

import com.bittercode.service.SessionManager;
import com.fasterxml.jackson.databind.ObjectMapper;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * Redis-based implementation of SessionManager using Azure Cache for Redis.
 * This implementation provides distributed session storage for cloud-native stateless architecture.
 * 
 * Configuration is loaded from application.properties with environment variable overrides:
 * - REDIS_HOST: Azure Cache for Redis hostname
 * - REDIS_PORT: Redis port (6380 for SSL, 6379 for non-SSL)
 * - REDIS_PASSWORD: Redis access key
 * - REDIS_SSL_ENABLED: Enable SSL/TLS (true for Azure)
 * - REDIS_SESSION_TTL: Session expiration time in seconds
 */
public class RedisSessionManager implements SessionManager {

    private static RedisSessionManager instance;
    private final JedisPool jedisPool;
    private final ObjectMapper objectMapper;
    private final int sessionTTL;
    private static final String SESSION_PREFIX = "session:";

    private RedisSessionManager() {
        Properties props = loadProperties();
        
        String host = getProperty(props, "redis.host", "REDIS_HOST", "localhost");
        int port = Integer.parseInt(getProperty(props, "redis.port", "REDIS_PORT", "6379"));
        String password = getProperty(props, "redis.password", "REDIS_PASSWORD", null);
        boolean sslEnabled = Boolean.parseBoolean(getProperty(props, "redis.ssl.enabled", "REDIS_SSL_ENABLED", "false"));
        int timeout = Integer.parseInt(getProperty(props, "redis.timeout", "REDIS_TIMEOUT", "2000"));
        this.sessionTTL = Integer.parseInt(getProperty(props, "redis.session.ttl", "REDIS_SESSION_TTL", "1800"));

        JedisPoolConfig poolConfig = new JedisPoolConfig();
        poolConfig.setMaxTotal(20);
        poolConfig.setMaxIdle(10);
        poolConfig.setMinIdle(5);
        poolConfig.setTestOnBorrow(true);
        poolConfig.setTestOnReturn(true);
        poolConfig.setTestWhileIdle(true);

        if (password != null && !password.isEmpty()) {
            this.jedisPool = new JedisPool(poolConfig, host, port, timeout, password, sslEnabled);
        } else {
            this.jedisPool = new JedisPool(poolConfig, host, port, timeout);
        }

        this.objectMapper = new ObjectMapper();
    }

    /**
     * Get singleton instance of RedisSessionManager
     */
    public static synchronized RedisSessionManager getInstance() {
        if (instance == null) {
            instance = new RedisSessionManager();
        }
        return instance;
    }

    private Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("application.properties")) {
            if (input != null) {
                props.load(input);
            }
        } catch (IOException e) {
            System.err.println("Warning: Could not load application.properties, using defaults: " + e.getMessage());
        }
        return props;
    }

    private String getProperty(Properties props, String propKey, String envKey, String defaultValue) {
        // Environment variable takes precedence
        String envValue = System.getenv(envKey);
        if (envValue != null && !envValue.isEmpty()) {
            return envValue;
        }
        // Then check properties file
        String propValue = props.getProperty(propKey);
        if (propValue != null && !propValue.isEmpty()) {
            return propValue;
        }
        // Finally use default
        return defaultValue;
    }

    private String getSessionKey(String sessionId, String key) {
        return SESSION_PREFIX + sessionId + ":" + key;
    }

    private String getSessionPattern(String sessionId) {
        return SESSION_PREFIX + sessionId + ":*";
    }

    @Override
    public void setAttribute(String sessionId, String key, Object value) {
        if (sessionId == null || key == null || value == null) {
            return;
        }

        try (Jedis jedis = jedisPool.getResource()) {
            String redisKey = getSessionKey(sessionId, key);
            String jsonValue;
            
            if (value instanceof String) {
                jsonValue = (String) value;
            } else if (value instanceof Number) {
                jsonValue = value.toString();
            } else {
                jsonValue = objectMapper.writeValueAsString(value);
            }
            
            jedis.setex(redisKey, sessionTTL, jsonValue);
        } catch (Exception e) {
            System.err.println("Error setting session attribute: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Override
    public <T> T getAttribute(String sessionId, String key, Class<T> clazz) {
        if (sessionId == null || key == null) {
            return null;
        }

        try (Jedis jedis = jedisPool.getResource()) {
            String redisKey = getSessionKey(sessionId, key);
            String jsonValue = jedis.get(redisKey);
            
            if (jsonValue == null) {
                return null;
            }

            // Refresh TTL on access
            jedis.expire(redisKey, sessionTTL);

            if (clazz == String.class) {
                return clazz.cast(jsonValue);
            } else if (clazz == Integer.class) {
                return clazz.cast(Integer.parseInt(jsonValue));
            } else if (clazz == Long.class) {
                return clazz.cast(Long.parseLong(jsonValue));
            } else if (clazz == Boolean.class) {
                return clazz.cast(Boolean.parseBoolean(jsonValue));
            } else {
                return objectMapper.readValue(jsonValue, clazz);
            }
        } catch (Exception e) {
            System.err.println("Error getting session attribute: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    @Override
    public String getAttributeAsString(String sessionId, String key) {
        return getAttribute(sessionId, key, String.class);
    }

    @Override
    public void removeAttribute(String sessionId, String key) {
        if (sessionId == null || key == null) {
            return;
        }

        try (Jedis jedis = jedisPool.getResource()) {
            String redisKey = getSessionKey(sessionId, key);
            jedis.del(redisKey);
        } catch (Exception e) {
            System.err.println("Error removing session attribute: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Override
    public void invalidateSession(String sessionId) {
        if (sessionId == null) {
            return;
        }

        try (Jedis jedis = jedisPool.getResource()) {
            String pattern = getSessionPattern(sessionId);
            Set<String> keys = jedis.keys(pattern);
            if (keys != null && !keys.isEmpty()) {
                jedis.del(keys.toArray(new String[0]));
            }
        } catch (Exception e) {
            System.err.println("Error invalidating session: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Override
    public boolean hasAttribute(String sessionId, String key) {
        if (sessionId == null || key == null) {
            return false;
        }

        try (Jedis jedis = jedisPool.getResource()) {
            String redisKey = getSessionKey(sessionId, key);
            return jedis.exists(redisKey);
        } catch (Exception e) {
            System.err.println("Error checking session attribute: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public Map<String, String> getAllAttributes(String sessionId) {
        Map<String, String> attributes = new HashMap<>();
        if (sessionId == null) {
            return attributes;
        }

        try (Jedis jedis = jedisPool.getResource()) {
            String pattern = getSessionPattern(sessionId);
            Set<String> keys = jedis.keys(pattern);
            
            if (keys != null) {
                for (String key : keys) {
                    String value = jedis.get(key);
                    if (value != null) {
                        // Extract the attribute name from the full key
                        String attrName = key.substring((SESSION_PREFIX + sessionId + ":").length());
                        attributes.put(attrName, value);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error getting all session attributes: " + e.getMessage());
            e.printStackTrace();
        }

        return attributes;
    }

    @Override
    public void refreshSession(String sessionId) {
        if (sessionId == null) {
            return;
        }

        try (Jedis jedis = jedisPool.getResource()) {
            String pattern = getSessionPattern(sessionId);
            Set<String> keys = jedis.keys(pattern);
            
            if (keys != null) {
                for (String key : keys) {
                    jedis.expire(key, sessionTTL);
                }
            }
        } catch (Exception e) {
            System.err.println("Error refreshing session: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Close the Jedis pool (call on application shutdown)
     */
    public void close() {
        if (jedisPool != null && !jedisPool.isClosed()) {
            jedisPool.close();
        }
    }
}
