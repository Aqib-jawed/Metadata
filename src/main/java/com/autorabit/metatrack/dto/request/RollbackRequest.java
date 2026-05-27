package com.autorabit.metatrack.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Request body for rolling back a metadata object to a previous version.
 *
 * @param targetVersion the version number to restore (must be ≥ 1)
 * @param reason        optional human explanation for the rollback
 */
public record RollbackRequest(

        @NotNull(message = "targetVersion must not be null")
        @Min(value = 1, message = "targetVersion must be at least 1")
        Integer targetVersion,

        String reason
) {}
