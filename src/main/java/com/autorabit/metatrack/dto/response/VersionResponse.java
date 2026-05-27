package com.autorabit.metatrack.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Represents a single version entry in version history or a rollback result.
 *
 * @param id            version UUID
 * @param objectId      parent object UUID
 * @param versionNumber monotonically increasing version number (per object)
 * @param payload       the raw JSON payload (only populated for single-version endpoints)
 * @param checksum      SHA-256 of the canonical payload
 * @param changeSummary optional human description
 * @param createdBy     username who created this version
 * @param createdAt     creation timestamp
 * @param isRollback    {@code true} if produced by a rollback operation
 * @param rollbackFrom  source version number when {@code isRollback} is {@code true}
 */
public record VersionResponse(
        UUID id,
        UUID objectId,
        Integer versionNumber,
        Object payload,
        String checksum,
        String changeSummary,
        String createdBy,
        LocalDateTime createdAt,
        Boolean isRollback,
        Integer rollbackFrom
) {}
