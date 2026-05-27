package com.autorabit.metatrack.util;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Describes a single field-level difference detected by the {@link DiffEngine}.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DiffEntry {

    /**
     * Dot-notation path to the changed field, e.g. {@code "fields.apiName"} or
     * {@code "sections[0].heading"}.
     */
    private String path;

    /** Classification of the change. */
    private ChangeType changeType;

    /**
     * The value present in the baseline (from) version.
     * {@code null} for {@link ChangeType#ADDED} entries.
     */
    private String oldValue;

    /**
     * The value present in the target (to) version.
     * {@code null} for {@link ChangeType#REMOVED} entries.
     */
    private String newValue;
}
