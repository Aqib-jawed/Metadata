package com.autorabit.metatrack.service;

import com.autorabit.metatrack.dto.request.CreateMetadataRequest;
import com.autorabit.metatrack.dto.request.UpdateMetadataRequest;
import com.autorabit.metatrack.dto.response.MetadataObjectDetailResponse;
import com.autorabit.metatrack.dto.response.MetadataObjectSummaryResponse;
import com.autorabit.metatrack.dto.response.VersionResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Core service interface for managing metadata objects and their version history.
 * <p>
 * All write operations go through this interface, ensuring business rules such as
 * checksum guards, version auto-increment, and soft-delete semantics are enforced
 * regardless of the calling context.
 * </p>
 */
public interface MetadataService {

    /**
     * Creates a new metadata object and immediately persists version 1 with the
     * supplied payload.
     *
     * @param request   the creation request containing namespace, type, name, and payload
     * @param createdBy the username of the authenticated principal
     * @return the full detail view of the newly created object
     */
    MetadataObjectDetailResponse createMetadata(CreateMetadataRequest request, String createdBy);

    /**
     * Returns a paginated list of active metadata objects, optionally filtered by namespace and/or type.
     *
     * @param namespace optional namespace filter
     * @param type      optional type filter
     * @param pageable  pagination and sorting parameters
     * @return a page of summary responses
     */
    Page<MetadataObjectSummaryResponse> listMetadata(String namespace, String type, Pageable pageable);

    /**
     * Returns the full detail view of a single active metadata object, including its
     * current (latest) payload.
     *
     * @param namespace the namespace segment of the composite key
     * @param type      the type segment of the composite key
     * @param name      the name segment of the composite key
     * @return the detail response
     * @throws com.autorabit.metatrack.exception.ResourceNotFoundException if not found
     */
    MetadataObjectDetailResponse getMetadata(String namespace, String type, String name);

    /**
     * Adds a new immutable version to an existing metadata object.
     * Rejects the update if the payload is identical to the current latest version.
     *
     * @param namespace  the namespace segment
     * @param type       the type segment
     * @param name       the name segment
     * @param request    the update request containing the new payload
     * @param updatedBy  the username of the authenticated principal
     * @return the updated detail view (reflecting the new version)
     * @throws com.autorabit.metatrack.exception.ResourceNotFoundException if not found
     * @throws com.autorabit.metatrack.exception.ChecksumConflictException if payload is unchanged
     */
    MetadataObjectDetailResponse updateMetadata(
            String namespace, String type, String name,
            UpdateMetadataRequest request, String updatedBy);

    /**
     * Soft-deletes a metadata object by setting {@code is_active = false}.
     * The object and all its versions remain in the database for audit purposes.
     *
     * @param namespace the namespace segment
     * @param type      the type segment
     * @param name      the name segment
     * @throws com.autorabit.metatrack.exception.ResourceNotFoundException if not found
     */
    void deleteMetadata(String namespace, String type, String name);

    /**
     * Returns paginated version history for a metadata object, ordered newest first.
     *
     * @param namespace the namespace segment
     * @param type      the type segment
     * @param name      the name segment
     * @param pageable  pagination parameters
     * @return a page of version summaries (payload omitted in list view)
     */
    Page<VersionResponse> getVersionHistory(String namespace, String type, String name, Pageable pageable);

    /**
     * Returns the full payload of a specific version of a metadata object.
     *
     * @param namespace     the namespace segment
     * @param type          the type segment
     * @param name          the name segment
     * @param versionNumber the exact version number to retrieve
     * @return the version response including the full payload
     * @throws com.autorabit.metatrack.exception.ResourceNotFoundException if the object is not found
     * @throws com.autorabit.metatrack.exception.InvalidVersionException   if the version does not exist
     */
    VersionResponse getVersion(String namespace, String type, String name, int versionNumber);
}
