package com.autorabit.metatrack.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Lightweight summary of a {@code MetadataObject} with its current version number.
 * Returned in paginated list endpoints.
 *
 * @param id            object UUID
 * @param namespace     namespace segment
 * @param type          type segment
 * @param name          name segment
 * @param description   optional description
 * @param latestVersion the highest version number currently stored
 * @param createdBy     username of the creator
 * @param createdAt     creation timestamp
 * @param updatedAt     last modification timestamp
 * @param isActive      soft-delete flag
 */
public record MetadataObjectSummaryResponse(
        UUID id,
        String namespace,
        String type,
        String name,
        String description,
        Integer latestVersion,
        String createdBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Boolean isActive
) {}
