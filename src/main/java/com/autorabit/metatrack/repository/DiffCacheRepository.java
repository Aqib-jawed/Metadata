package com.autorabit.metatrack.repository;

import com.autorabit.metatrack.entity.DiffCache;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link DiffCache} entities.
 * Provides cache-hit lookups by the (objectId, versionFrom, versionTo) triple.
 */
@Repository
public interface DiffCacheRepository extends JpaRepository<DiffCache, UUID> {

    /**
     * Attempts to find a previously computed diff result for the given triple.
     *
     * @param objectId    the metadata object UUID
     * @param versionFrom the baseline version number
     * @param versionTo   the target version number
     * @return an {@link Optional} with the cached entry, or empty on a cache miss
     */
    Optional<DiffCache> findByObjectIdAndVersionFromAndVersionTo(
            UUID objectId, int versionFrom, int versionTo);
}
