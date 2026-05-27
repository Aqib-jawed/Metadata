package com.autorabit.metatrack.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request body for creating a new metadata object with its first version.
 *
 * @param namespace     logical namespace, e.g. "salesforce"
 * @param type          metadata type, e.g. "FieldDefinition"
 * @param name          artifact name, unique within (namespace, type)
 * @param description   optional human-readable description
 * @param payload       the initial JSON payload (raw string)
 * @param changeSummary optional human description of this first version
 */
public record CreateMetadataRequest(

        @NotBlank(message = "namespace must not be blank")
        @Size(max = 100, message = "namespace must be at most 100 characters")
        String namespace,

        @NotBlank(message = "type must not be blank")
        @Size(max = 100, message = "type must be at most 100 characters")
        String type,

        @NotBlank(message = "name must not be blank")
        @Size(max = 255, message = "name must be at most 255 characters")
        String name,

        String description,

        @NotBlank(message = "payload must not be blank")
        String payload,

        String changeSummary
) {}
