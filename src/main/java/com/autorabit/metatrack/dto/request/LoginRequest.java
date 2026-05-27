package com.autorabit.metatrack.dto.request;

import jakarta.validation.constraints.NotBlank;

/**
 * Request body for authenticating an existing user and obtaining a JWT.
 *
 * @param username the user's login handle
 * @param password the user's plain-text password
 */
public record LoginRequest(

        @NotBlank(message = "username must not be blank")
        String username,

        @NotBlank(message = "password must not be blank")
        String password
) {}
