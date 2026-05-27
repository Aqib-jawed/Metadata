package com.autorabit.metatrack.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request body for registering a new application user.
 *
 * @param username the desired login handle (3–100 chars)
 * @param email    valid email address
 * @param password plain-text password that will be BCrypt-hashed before storage
 */
public record RegisterRequest(

        @NotBlank(message = "username must not be blank")
        @Size(min = 3, max = 100, message = "username must be between 3 and 100 characters")
        String username,

        @NotBlank(message = "email must not be blank")
        @Email(message = "email must be a valid email address")
        String email,

        @NotBlank(message = "password must not be blank")
        @Size(min = 8, message = "password must be at least 8 characters")
        String password
) {}
