package com.autorabit.metatrack.dto.response;

/**
 * Response body returned after a successful login.
 *
 * @param token     the signed JWT to include as {@code Authorization: Bearer <token>}
 * @param tokenType always {@code "Bearer"}
 * @param username  the authenticated user's login handle
 * @param role      the user's role claim embedded in the token
 * @param expiresIn token lifetime in seconds
 */
public record AuthResponse(
        String token,
        String tokenType,
        String username,
        String role,
        long expiresIn
) {}
