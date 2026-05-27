package com.autorabit.metatrack.dto.request;

import jakarta.validation.constraints.NotBlank;

/**
 * Request body for adding a new version to an existing metadata object.
 *
 * @param payload       the updated JSON payload (raw string)
 * @param changeSummary optional human description of what changed
 */
public record UpdateMetadataRequest(

        @NotBlank(message = "payload must not be blank")
        String payload,

        String changeSummary
) {}
