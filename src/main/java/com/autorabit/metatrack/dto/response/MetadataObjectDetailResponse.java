package com.autorabit.metatrack.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Full detail view of a {@code MetadataObject} including its current JSON payload.
 *
 * @param id             object UUID
 * @param namespace      namespace segment
 * @param type           type segment
 * @param name           name segment
 * @param description    optional description
 * @param latestVersion  current version number
 * @param currentPayload the JSON payload of the latest version (raw string)
 * @param checksum       SHA-256 of the latest version's canonical payload
 * @param createdBy      username of the creator
 * @param createdAt      creation timestamp
 * @param updatedAt      last modification timestamp
 * @param isActive       soft-delete flag
 */
public record MetadataObjectDetailResponse(
        UUID id,
        String namespace,
        String type,
        String name,
        String description,
        Integer latestVersion,
        Object currentPayload,
        String checksum,
        String createdBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Boolean isActive
) {}
