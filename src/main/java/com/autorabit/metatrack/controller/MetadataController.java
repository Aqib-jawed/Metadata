package com.autorabit.metatrack.controller;

import com.autorabit.metatrack.dto.request.CreateMetadataRequest;
import com.autorabit.metatrack.dto.request.RollbackRequest;
import com.autorabit.metatrack.dto.request.UpdateMetadataRequest;
import com.autorabit.metatrack.dto.response.DiffResponse;
import com.autorabit.metatrack.dto.response.MetadataObjectDetailResponse;
import com.autorabit.metatrack.dto.response.MetadataObjectSummaryResponse;
import com.autorabit.metatrack.dto.response.VersionResponse;
import com.autorabit.metatrack.service.DiffService;
import com.autorabit.metatrack.service.MetadataService;
import com.autorabit.metatrack.service.RollbackService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller exposing all metadata object and versioning endpoints.
 * <p>
 * All endpoints require a valid JWT. No business logic lives here — the controller
 * only validates input, delegates to services, and maps the result to an HTTP response.
 * </p>
 */
@RestController
@RequestMapping("/api/metadata")
@RequiredArgsConstructor
@Tag(name = "Metadata", description = "Create, read, update, version, diff, and roll back metadata objects")
public class MetadataController {

    private final MetadataService metadataService;
    private final DiffService diffService;
    private final RollbackService rollbackService;

    // -----------------------------------------------------------------------
    // CRUD
    // -----------------------------------------------------------------------

    /**
     * Creates a new metadata object with version 1.
     *
     * @param request        the creation request body
     * @param authentication the authenticated principal (provides {@code createdBy})
     * @return HTTP 201 with the full detail of the newly created object
     */
    @PostMapping
    @Operation(summary = "Create a metadata object",
               description = "Registers a new artifact and persists its first version.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Object created"),
            @ApiResponse(responseCode = "400", description = "Validation error or invalid JSON payload"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
    })
    public ResponseEntity<MetadataObjectDetailResponse> createMetadata(
            @Valid @RequestBody CreateMetadataRequest request,
            Authentication authentication) {

        String username = authentication.getName();
        MetadataObjectDetailResponse response = metadataService.createMetadata(request, username);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Returns a paginated list of active metadata objects, optionally filtered by namespace and type.
     *
     * @param namespace optional namespace filter
     * @param type      optional type filter
     * @param pageable  pagination parameters (default page size: 20)
     * @return HTTP 200 with a page of summary responses
     */
    @GetMapping
    @Operation(summary = "List metadata objects",
               description = "Returns active objects with optional namespace/type filters. Paginated.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List returned"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
    })
    public ResponseEntity<Page<MetadataObjectSummaryResponse>> listMetadata(
            @Parameter(description = "Filter by namespace") @RequestParam(required = false) String namespace,
            @Parameter(description = "Filter by type")      @RequestParam(required = false) String type,
            @PageableDefault(size = 20) Pageable pageable) {

        return ResponseEntity.ok(metadataService.listMetadata(namespace, type, pageable));
    }

    /**
     * Returns the full detail of a single metadata object with its current payload.
     *
     * @param namespace the namespace path variable
     * @param type      the type path variable
     * @param name      the name path variable
     * @return HTTP 200 with the detail response
     */
    @GetMapping("/{namespace}/{type}/{name}")
    @Operation(summary = "Get a metadata object",
               description = "Returns the full object including its latest JSON payload.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Object found"),
            @ApiResponse(responseCode = "404", description = "Object not found"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
    })
    public ResponseEntity<MetadataObjectDetailResponse> getMetadata(
            @PathVariable String namespace,
            @PathVariable String type,
            @PathVariable String name) {

        return ResponseEntity.ok(metadataService.getMetadata(namespace, type, name));
    }

    /**
     * Saves a new version of an existing metadata object.
     * Rejects the request with HTTP 409 if the payload is identical to the current version.
     *
     * @param namespace      the namespace path variable
     * @param type           the type path variable
     * @param name           the name path variable
     * @param request        the update request body
     * @param authentication the authenticated principal
     * @return HTTP 200 with the updated detail response
     */
    @PutMapping("/{namespace}/{type}/{name}")
    @Operation(summary = "Update a metadata object (add new version)",
               description = "Appends a new immutable version. Rejects if payload is identical to current version.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "New version saved"),
            @ApiResponse(responseCode = "400", description = "Validation error or invalid JSON payload"),
            @ApiResponse(responseCode = "404", description = "Object not found"),
            @ApiResponse(responseCode = "409", description = "Payload identical to current version (checksum conflict)"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
    })
    public ResponseEntity<MetadataObjectDetailResponse> updateMetadata(
            @PathVariable String namespace,
            @PathVariable String type,
            @PathVariable String name,
            @Valid @RequestBody UpdateMetadataRequest request,
            Authentication authentication) {

        String username = authentication.getName();
        return ResponseEntity.ok(metadataService.updateMetadata(namespace, type, name, request, username));
    }

    /**
     * Soft-deletes a metadata object by setting {@code is_active = false}.
     * All version history is preserved.
     *
     * @param namespace the namespace path variable
     * @param type      the type path variable
     * @param name      the name path variable
     * @return HTTP 204 No Content
     */
    @DeleteMapping("/{namespace}/{type}/{name}")
    @Operation(summary = "Soft-delete a metadata object",
               description = "Sets is_active=false. All version history is preserved for audit.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Object soft-deleted"),
            @ApiResponse(responseCode = "404", description = "Object not found"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
    })
    public ResponseEntity<Void> deleteMetadata(
            @PathVariable String namespace,
            @PathVariable String type,
            @PathVariable String name) {

        metadataService.deleteMetadata(namespace, type, name);
        return ResponseEntity.noContent().build();
    }

    // -----------------------------------------------------------------------
    // Versioning
    // -----------------------------------------------------------------------

    /**
     * Returns paginated version history for a metadata object.
     *
     * @param namespace the namespace path variable
     * @param type      the type path variable
     * @param name      the name path variable
     * @param pageable  pagination parameters
     * @return HTTP 200 with a page of version summaries (payload omitted)
     */
    @GetMapping("/{namespace}/{type}/{name}/history")
    @Operation(summary = "Get version history",
               description = "Returns all versions ordered newest first. Payload is omitted in list view.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "History returned"),
            @ApiResponse(responseCode = "404", description = "Object not found"),
    })
    public ResponseEntity<Page<VersionResponse>> getHistory(
            @PathVariable String namespace,
            @PathVariable String type,
            @PathVariable String name,
            @PageableDefault(size = 20) Pageable pageable) {

        return ResponseEntity.ok(metadataService.getVersionHistory(namespace, type, name, pageable));
    }

    /**
     * Returns the full payload of a specific version.
     *
     * @param namespace     the namespace path variable
     * @param type          the type path variable
     * @param name          the name path variable
     * @param versionNumber the exact version number to retrieve
     * @return HTTP 200 with the version response including payload
     */
    @GetMapping("/{namespace}/{type}/{name}/versions/{versionNumber}")
    @Operation(summary = "Get a specific version",
               description = "Returns the full JSON payload of the requested version number.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Version found"),
            @ApiResponse(responseCode = "400", description = "Version number does not exist"),
            @ApiResponse(responseCode = "404", description = "Object not found"),
    })
    public ResponseEntity<VersionResponse> getVersion(
            @PathVariable String namespace,
            @PathVariable String type,
            @PathVariable String name,
            @PathVariable int versionNumber) {

        return ResponseEntity.ok(metadataService.getVersion(namespace, type, name, versionNumber));
    }

    /**
     * Computes (or retrieves from cache) the diff between two versions.
     *
     * @param namespace the namespace path variable
     * @param type      the type path variable
     * @param name      the name path variable
     * @param from      the baseline version number
     * @param to        the target version number
     * @return HTTP 200 with the {@link DiffResponse}
     */
    @GetMapping("/{namespace}/{type}/{name}/diff")
    @Operation(summary = "Diff two versions",
               description = "Returns field-level changes between two versions. Results are cached.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Diff computed or returned from cache"),
            @ApiResponse(responseCode = "400", description = "Invalid version numbers"),
            @ApiResponse(responseCode = "404", description = "Object not found"),
    })
    public ResponseEntity<DiffResponse> getDiff(
            @PathVariable String namespace,
            @PathVariable String type,
            @PathVariable String name,
            @Parameter(description = "Baseline version number") @RequestParam int from,
            @Parameter(description = "Target version number")   @RequestParam int to) {

        return ResponseEntity.ok(diffService.computeDiff(namespace, type, name, from, to));
    }

    /**
     * Rolls back a metadata object to a previous version by creating a new version
     * whose payload mirrors the target historical version.
     *
     * @param namespace      the namespace path variable
     * @param type           the type path variable
     * @param name           the name path variable
     * @param request        the rollback request body
     * @param authentication the authenticated principal
     * @return HTTP 201 with the newly created rollback version
     */
    @PostMapping("/{namespace}/{type}/{name}/rollback")
    @Operation(summary = "Roll back to a previous version",
               description = "Creates a new version restoring an earlier payload. History is never deleted.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Rollback version created"),
            @ApiResponse(responseCode = "400", description = "Target version does not exist"),
            @ApiResponse(responseCode = "404", description = "Object not found"),
    })
    public ResponseEntity<VersionResponse> rollback(
            @PathVariable String namespace,
            @PathVariable String type,
            @PathVariable String name,
            @Valid @RequestBody RollbackRequest request,
            Authentication authentication) {

        String username = authentication.getName();
        VersionResponse response = rollbackService.rollback(namespace, type, name, request, username);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
