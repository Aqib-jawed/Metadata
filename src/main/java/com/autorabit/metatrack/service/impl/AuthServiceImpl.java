package com.autorabit.metatrack.service.impl;

import com.autorabit.metatrack.dto.request.LoginRequest;
import com.autorabit.metatrack.dto.request.RegisterRequest;
import com.autorabit.metatrack.dto.response.AuthResponse;
import com.autorabit.metatrack.entity.AppUser;
import com.autorabit.metatrack.repository.AppUserRepository;
import com.autorabit.metatrack.security.JwtService;
import com.autorabit.metatrack.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * Default implementation of {@link AuthService}.
 * <p>
 * Handles user registration with BCrypt password hashing and login with
 * credential verification followed by JWT issuance.
 * </p>
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new IllegalArgumentException("Username '" + request.username() + "' is already taken");
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("Email '" + request.email() + "' is already registered");
        }

        AppUser user = AppUser.builder()
                .username(request.username())
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .role("USER")
                .build();
        userRepository.save(user);

        return issueToken(user);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        AppUser user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid username or password");
        }

        return issueToken(user);
    }

    // -----------------------------------------------------------------------
    // Private helpers
    // -----------------------------------------------------------------------

    /**
     * Generates a JWT for the given user and wraps it in an {@link AuthResponse}.
     *
     * @param user the authenticated or newly registered user
     * @return the auth response containing the signed token
     */
    private AuthResponse issueToken(AppUser user) {
        Map<String, Object> claims = Map.of("role", user.getRole());
        String token = jwtService.generateToken(user.getUsername(), claims);
        long expiresInSeconds = jwtService.getExpirationMs() / 1000;

        return new AuthResponse(token, "Bearer", user.getUsername(), user.getRole(), expiresInSeconds);
    }
}
