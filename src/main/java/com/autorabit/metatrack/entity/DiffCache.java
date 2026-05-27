package com.autorabit.metatrack.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Stores memoised diff results for a (object_id, version_from, version_to) triple,
 * preventing redundant recomputation of expensive JSON diffing operations.
 */
@Entity
@Table(
    name = "diff_cache",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_diff_cache",
        columnNames = {"object_id", "version_from", "version_to"}
    )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DiffCache {

    /** Surrogate primary key. */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    /** The metadata object this diff belongs to. */
    @Column(name = "object_id", nullable = false)
    private UUID objectId;

    /** Version number of the baseline (older) snapshot. */
    @Column(name = "version_from", nullable = false)
    private Integer versionFrom;

    /** Version number of the target (newer) snapshot. */
    @Column(name = "version_to", nullable = false)
    private Integer versionTo;

    /**
     * The serialised {@code DiffResult} JSON stored as a PostgreSQL JSONB column.
     */
    @Column(name = "diff_result", nullable = false, columnDefinition = "jsonb")
    private String diffResult;

    /** Timestamp when the diff was first computed and cached. */
    @Column(name = "computed_at", nullable = false, updatable = false)
    private LocalDateTime computedAt;

    /**
     * Sets the {@code computedAt} timestamp before the entity is persisted.
     */
    @PrePersist
    protected void onCreate() {
        this.computedAt = LocalDateTime.now();
    }
}
