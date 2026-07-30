package com.bittercode.service;

import javax.servlet.http.HttpSession;

import com.bittercode.model.StoreException;
import com.bittercode.model.User;
import com.bittercode.model.UserRole;

/**
 * UserService interface for user authentication and session management.
 * Session state is externalized to Azure Cache for Redis for cloud-native stateless architecture.
 */
public interface UserService {

    /**
     * Authenticate user and store session in Redis
     * @param role User role (CUSTOMER or SELLER)
     * @param email User email
     * @param password User password
     * @param session HTTP session (used to get session ID for Redis key)
     * @return User object if authentication successful, null otherwise
     * @throws StoreException if authentication fails
     */
    public User login(UserRole role, String email, String password, HttpSession session) throws StoreException;

    /**
     * Register a new user
     * @param role User role (CUSTOMER or SELLER)
     * @param user User object with registration details
     * @return Response message indicating success or failure
     * @throws StoreException if registration fails
     */
    public String register(UserRole role, User user) throws StoreException;

    /**
     * Check if user is logged in by querying Redis session store
     * @param role User role to check
     * @param session HTTP session (used to get session ID for Redis key)
     * @return true if user is logged in, false otherwise
     */
    public boolean isLoggedIn(UserRole role, HttpSession session);

    /**
     * Logout user and invalidate Redis session
     * @param session HTTP session (used to get session ID for Redis key)
     * @return true if logout successful
     */
    public boolean logout(HttpSession session);

}
