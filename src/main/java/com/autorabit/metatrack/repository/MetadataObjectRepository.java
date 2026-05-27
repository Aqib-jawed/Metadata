package com.autorabit.metatrack.repository;

import com.autorabit.metatrack.entity.MetadataObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link MetadataObject} entities.
 * All query methods automatically scope to active objects unless otherwise noted.
 */
@Repository
public interface MetadataObjectRepository extends JpaRepository<MetadataObject, UUID> {

    /**
     * Finds an active object by its composite natural key.
     *
     * @param namespace the namespace segment of the key
     * @param type      the type segment of the key
     * @param name      the name segment of the key
     * @return an {@link Optional} containing the matching object, or empty if not found
     */
    Optional<MetadataObject> findByNamespaceAndTypeAndNameAndIsActiveTrue(
            String namespace, String type, String name);

    /**
     * Returns a paginated list of active objects, optionally filtered by namespace and/or type.
     *
     * @param namespace optional namespace filter; pass {@code null} to skip
     * @param type      optional type filter; pass {@code null} to skip
     * @param pageable  pagination and sorting parameters
     * @return a page of matching active objects
     */
    @Query("""
        SELECT m FROM MetadataObject m
        WHERE m.isActive = true
          AND (:namespace IS NULL OR m.namespace = :namespace)
          AND (:type IS NULL OR m.type = :type)
        """)
    Page<MetadataObject> findAllActiveFiltered(
            @Param("namespace") String namespace,
            @Param("type") String type,
            Pageable pageable);

    /**
     * Checks whether an active object exists for the given composite key.
     *
     * @param namespace the namespace segment
     * @param type      the type segment
     * @param name      the name segment
     * @return {@code true} if an active record exists
     */
    boolean existsByNamespaceAndTypeAndNameAndIsActiveTrue(
            String namespace, String type, String name);
}
