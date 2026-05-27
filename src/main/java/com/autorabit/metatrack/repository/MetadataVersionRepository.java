package com.autorabit.metatrack.repository;

import com.autorabit.metatrack.entity.MetadataVersion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link MetadataVersion} entities.
 * Versions are immutable — this repository provides read + insert access only.
 */
@Repository
public interface MetadataVersionRepository extends JpaRepository<MetadataVersion, UUID> {

    /**
     * Returns the latest version (highest version_number) for a given object.
     *
     * @param objectId the parent object's UUID
     * @return an {@link Optional} containing the latest version, or empty if none exist
     */
    Optional<MetadataVersion> findFirstByMetadataObject_IdOrderByVersionNumberDesc(UUID objectId);

    /**
     * Returns a specific version by object and version number.
     *
     * @param objectId      the parent object's UUID
     * @param versionNumber the exact version number to retrieve
     * @return an {@link Optional} containing the matching version, or empty if not found
     */
    Optional<MetadataVersion> findByMetadataObject_IdAndVersionNumber(UUID objectId, int versionNumber);

    /**
     * Returns paginated version history for a given object, ordered newest first.
     *
     * @param objectId the parent object's UUID
     * @param pageable pagination parameters
     * @return a page of versions sorted by version_number descending
     */
    Page<MetadataVersion> findByMetadataObject_IdOrderByVersionNumberDesc(UUID objectId, Pageable pageable);

    /**
     * Computes the next version number for a given object by incrementing the current maximum.
     *
     * @param objectId the parent object's UUID
     * @return the next version number (1 if no versions exist yet)
     */
    @Query("""
        SELECT COALESCE(MAX(v.versionNumber), 0) + 1
        FROM MetadataVersion v
        WHERE v.metadataObject.id = :objectId
        """)
    int findNextVersionNumber(@Param("objectId") UUID objectId);
}
