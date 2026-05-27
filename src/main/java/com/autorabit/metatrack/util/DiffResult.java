package com.autorabit.metatrack.util;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Aggregates all {@link DiffEntry} items produced by the {@link DiffEngine}
 * for a specific version pair.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DiffResult {

    /** Ordered list of field-level differences; empty if payloads are identical. */
    private List<DiffEntry> entries;

    /**
     * Convenience accessor for the total number of detected changes.
     *
     * @return the size of {@link #entries}
     */
    public int totalChanges() {
        return entries == null ? 0 : entries.size();
    }
}
