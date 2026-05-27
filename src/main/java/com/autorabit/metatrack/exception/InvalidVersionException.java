package com.autorabit.metatrack.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when a referenced version number does not exist or the from/to
 * range for a diff request is invalid.
 * Maps to HTTP 400 Bad Request.
 */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidVersionException extends RuntimeException {

    /**
     * @param message human-readable description of the invalid version reference
     */
    public InvalidVersionException(String message) {
        super(message);
    }
}
