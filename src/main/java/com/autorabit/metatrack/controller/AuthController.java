package com.autorabit.metatrack.controller;

import com.autorabit.metatrack.dto.request.LoginRequest;
import com.autorabit.metatrack.dto.request.RegisterRequest;
import com.autorabit.metatrack.dto.response.AuthResponse;
import com.autorabit.metatrack.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for user registration and authentication.
 * <p>
 * All endpoints in this controller are publicly accessible (no JWT required).
 * </p>
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Register and authenticate users; obtain JWTs")
public class AuthController {

    private final AuthService authService;

    /**
     * Registers a new user account and returns a JWT for immediate use.
     *
     * @param request the registration body (username, email, password)
     * @return HTTP 201 with the {@link AuthResponse} containing the signed JWT
     */
    @PostMapping("/register")
    @Operation(summary = "Register a new user",
               description = "Creates a new user account with BCrypt-hashed password and returns a JWT.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "User registered successfully"),
            @ApiResponse(responseCode = "400", description = "Validation error or duplicate username/email"),
    })
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    /**
     * Authenticates an existing user and returns a signed JWT.
     *
     * @param request the login body (username, password)
     * @return HTTP 200 with the {@link AuthResponse} containing the signed JWT
     */
    @PostMapping("/login")
    @Operation(summary = "Login and obtain a JWT",
               description = "Verifies credentials and returns a signed JWT valid for 24 hours.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Login successful"),
            @ApiResponse(responseCode = "401", description = "Invalid credentials"),
    })
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }
}
