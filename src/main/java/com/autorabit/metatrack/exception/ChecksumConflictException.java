package com.autorabit.metatrack.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when an attempt is made to save a new version whose payload is
 * identical (by SHA-256 checksum) to the current latest version.
 * Maps to HTTP 409 Conflict.
 */
@ResponseStatus(HttpStatus.CONFLICT)
public class ChecksumConflictException extends RuntimeException {

    /**
     * @param message description including the conflicting version number,
     *                e.g. "No changes detected — payload is identical to version 3"
     */
    public ChecksumConflictException(String message) {
        super(message);
    }
}
