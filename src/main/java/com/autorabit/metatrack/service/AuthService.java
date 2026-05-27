package com.autorabit.metatrack.service;

import com.autorabit.metatrack.dto.request.LoginRequest;
import com.autorabit.metatrack.dto.request.RegisterRequest;
import com.autorabit.metatrack.dto.response.AuthResponse;

/**
 * Service interface for user registration and authentication.
 */
public interface AuthService {

    /**
     * Registers a new user account with BCrypt-hashed password.
     *
     * @param request the registration details (username, email, password)
     * @return an {@link AuthResponse} containing a JWT for immediate use
     * @throws IllegalArgumentException if the username or email is already taken
     */
    AuthResponse register(RegisterRequest request);

    /**
     * Authenticates a user by verifying their password and issues a JWT.
     *
     * @param request the login credentials (username, password)
     * @return an {@link AuthResponse} containing the signed JWT
     * @throws org.springframework.security.authentication.BadCredentialsException if credentials are invalid
     */
    AuthResponse login(LoginRequest request);
}
