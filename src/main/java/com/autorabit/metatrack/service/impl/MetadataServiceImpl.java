package com.autorabit.metatrack.service.impl;

import com.autorabit.metatrack.dto.request.CreateMetadataRequest;
import com.autorabit.metatrack.dto.request.UpdateMetadataRequest;
import com.autorabit.metatrack.dto.response.MetadataObjectDetailResponse;
import com.autorabit.metatrack.dto.response.MetadataObjectSummaryResponse;
import com.autorabit.metatrack.dto.response.VersionResponse;
import com.autorabit.metatrack.entity.MetadataObject;
import com.autorabit.metatrack.entity.MetadataVersion;
import com.autorabit.metatrack.exception.ChecksumConflictException;
import com.autorabit.metatrack.exception.InvalidVersionException;
import com.autorabit.metatrack.exception.ResourceNotFoundException;
import com.autorabit.metatrack.repository.MetadataObjectRepository;
import com.autorabit.metatrack.repository.MetadataVersionRepository;
import com.autorabit.metatrack.service.MetadataService;
import com.autorabit.metatrack.util.ChecksumService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Default implementation of {@link MetadataService}.
 * <p>
 * Enforces the checksum guard, auto-increments version numbers, and delegates
 * payload serialisation to {@link ObjectMapper} and {@link ChecksumService}.
 * </p>
 */
@Service
@RequiredArgsConstructor
public class MetadataServiceImpl implements MetadataService {

    private final MetadataObjectRepository objectRepository;
    private final MetadataVersionRepository versionRepository;
    private final ChecksumService checksumService;
    private final ObjectMapper objectMapper;

    // -----------------------------------------------------------------------
    // Create
    // -----------------------------------------------------------------------

    /**
     * {@inheritDoc}
     * <p>Validates the JSON payload, computes the checksum, and persists both
     * the {@link MetadataObject} and version 1 in a single transaction.</p>
     */
    @Override
    @Transactional
    public MetadataObjectDetailResponse createMetadata(CreateMetadataRequest request, String createdBy) {
        validateJsonPayload(request.payload());

        MetadataObject object = MetadataObject.builder()
                .namespace(request.namespace())
                .type(request.type())
                .name(request.name())
                .description(request.description())
                .createdBy(createdBy)
                .isActive(true)
                .build();
        object = objectRepository.save(object);

        MetadataVersion version = buildVersion(object, request.payload(),
                request.changeSummary(), createdBy, 1, false, null);
        versionRepository.save(version);

        return toDetailResponse(object, version);
    }

    // -----------------------------------------------------------------------
    // Read
    // -----------------------------------------------------------------------

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public Page<MetadataObjectSummaryResponse> listMetadata(
            String namespace, String type, Pageable pageable) {

        return objectRepository.findAllActiveFiltered(namespace, type, pageable)
                .map(obj -> {
                    Optional<MetadataVersion> latest =
                            versionRepository.findFirstByMetadataObject_IdOrderByVersionNumberDesc(obj.getId());
                    int latestNum = latest.map(MetadataVersion::getVersionNumber).orElse(0);
                    return toSummaryResponse(obj, latestNum);
                });
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public MetadataObjectDetailResponse getMetadata(String namespace, String type, String name) {
        MetadataObject object = requireActiveObject(namespace, type, name);
        MetadataVersion latest = requireLatestVersion(object.getId());
        return toDetailResponse(object, latest);
    }

    // -----------------------------------------------------------------------
    // Update
    // -----------------------------------------------------------------------

    /**
     * {@inheritDoc}
     * <p>Computes the checksum of the incoming payload and rejects it if it
     * matches the current latest version's checksum.</p>
     */
    @Override
    @Transactional
    public MetadataObjectDetailResponse updateMetadata(
            String namespace, String type, String name,
            UpdateMetadataRequest request, String updatedBy) {

        validateJsonPayload(request.payload());

        MetadataObject object = requireActiveObject(namespace, type, name);
        MetadataVersion currentLatest = requireLatestVersion(object.getId());

        String newChecksum = checksumService.computeChecksum(request.payload());
        if (newChecksum.equals(currentLatest.getChecksum())) {
            throw new ChecksumConflictException(
                    "No changes detected — payload is identical to version "
                            + currentLatest.getVersionNumber());
        }

        int nextVersionNumber = versionRepository.findNextVersionNumber(object.getId());
        MetadataVersion newVersion = buildVersion(object, request.payload(),
                request.changeSummary(), updatedBy, nextVersionNumber, false, null);
        versionRepository.save(newVersion);

        // Refresh updatedAt on the parent object
        objectRepository.save(object);

        return toDetailResponse(object, newVersion);
    }

    // -----------------------------------------------------------------------
    // Delete (soft)
    // -----------------------------------------------------------------------

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public void deleteMetadata(String namespace, String type, String name) {
        MetadataObject object = requireActiveObject(namespace, type, name);
        object.setIsActive(false);
        objectRepository.save(object);
    }

    // -----------------------------------------------------------------------
    // Version history
    // -----------------------------------------------------------------------

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public Page<VersionResponse> getVersionHistory(
            String namespace, String type, String name, Pageable pageable) {

        MetadataObject object = requireActiveObject(namespace, type, name);
        return versionRepository.findByMetadataObject_IdOrderByVersionNumberDesc(
                        object.getId(), pageable)
                .map(v -> toVersionResponse(v, false));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public VersionResponse getVersion(String namespace, String type, String name, int versionNumber) {
        MetadataObject object = requireActiveObject(namespace, type, name);
        MetadataVersion version = versionRepository
                .findByMetadataObject_IdAndVersionNumber(object.getId(), versionNumber)
                .orElseThrow(() -> new InvalidVersionException(
                        "Version " + versionNumber + " not found for " + namespace + "/" + type + "/" + name));
        return toVersionResponse(version, true);
    }

    // -----------------------------------------------------------------------
    // Package-level accessors used by RollbackServiceImpl
    // -----------------------------------------------------------------------

    /**
     * Finds and returns the active object or throws {@link ResourceNotFoundException}.
     *
     * @param namespace the namespace segment
     * @param type      the type segment
     * @param name      the name segment
     * @return the active {@link MetadataObject}
     */
    public MetadataObject requireActiveObject(String namespace, String type, String name) {
        return objectRepository.findByNamespaceAndTypeAndNameAndIsActiveTrue(namespace, type, name)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Metadata object not found: " + namespace + "/" + type + "/" + name));
    }

    /**
     * Returns the latest version for an object or throws {@link ResourceNotFoundException}.
     *
     * @param objectId the parent object UUID
     * @return the latest {@link MetadataVersion}
     */
    public MetadataVersion requireLatestVersion(java.util.UUID objectId) {
        return versionRepository.findFirstByMetadataObject_IdOrderByVersionNumberDesc(objectId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No versions found for object: " + objectId));
    }

    // -----------------------------------------------------------------------
    // Private helpers
    // -----------------------------------------------------------------------

    /**
     * Builds a new {@link MetadataVersion} entity without persisting it.
     */
    private MetadataVersion buildVersion(
            MetadataObject object, String payload, String changeSummary,
            String createdBy, int versionNumber, boolean isRollback, Integer rollbackFrom) {

        String checksum = checksumService.computeChecksum(payload);
        return MetadataVersion.builder()
                .metadataObject(object)
                .versionNumber(versionNumber)
                .payload(payload)
                .checksum(checksum)
                .changeSummary(changeSummary)
                .createdBy(createdBy)
                .isRollback(isRollback)
                .rollbackFrom(rollbackFrom)
                .build();
    }

    /**
     * Maps a {@link MetadataObject} and its latest {@link MetadataVersion} to a detail DTO.
     */
    private MetadataObjectDetailResponse toDetailResponse(MetadataObject obj, MetadataVersion version) {
        return new MetadataObjectDetailResponse(
                obj.getId(),
                obj.getNamespace(),
                obj.getType(),
                obj.getName(),
                obj.getDescription(),
                version.getVersionNumber(),
                parseJson(version.getPayload()),
                version.getChecksum(),
                obj.getCreatedBy(),
                obj.getCreatedAt(),
                obj.getUpdatedAt(),
                obj.getIsActive()
        );
    }

    /**
     * Maps a {@link MetadataObject} and its latest version number to a summary DTO.
     */
    private MetadataObjectSummaryResponse toSummaryResponse(MetadataObject obj, int latestVersion) {
        return new MetadataObjectSummaryResponse(
                obj.getId(),
                obj.getNamespace(),
                obj.getType(),
                obj.getName(),
                obj.getDescription(),
                latestVersion,
                obj.getCreatedBy(),
                obj.getCreatedAt(),
                obj.getUpdatedAt(),
                obj.getIsActive()
        );
    }

    /**
     * Maps a {@link MetadataVersion} to a version DTO, optionally including the payload.
     */
    VersionResponse toVersionResponse(MetadataVersion v, boolean includePayload) {
        return new VersionResponse(
                v.getId(),
                v.getMetadataObject().getId(),
                v.getVersionNumber(),
                includePayload ? parseJson(v.getPayload()) : null,
                v.getChecksum(),
                v.getChangeSummary(),
                v.getCreatedBy(),
                v.getCreatedAt(),
                v.getIsRollback(),
                v.getRollbackFrom()
        );
    }

    /**
     * Parses a raw JSON string into a generic {@link Object} for Jackson serialisation.
     * Returns the raw string on parse failure to avoid information loss.
     */
    private Object parseJson(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (JsonProcessingException e) {
            return json;
        }
    }

    /**
     * Validates that the supplied string is parseable as JSON.
     *
     * @param payload the raw string to validate
     * @throws IllegalArgumentException if the string is not valid JSON
     */
    private void validateJsonPayload(String payload) {
        try {
            objectMapper.readTree(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("payload must be valid JSON: " + e.getOriginalMessage());
        }
    }
}
