package com.autorabit.metatrack.util;

/**
 * Classifies the nature of a single field-level change between two JSON payloads.
 */
public enum ChangeType {

    /** A field present in the target version that was absent in the baseline. */
    ADDED,

    /** A field present in the baseline version that is absent in the target. */
    REMOVED,

    /** A field present in both versions whose value has changed. */
    MODIFIED
}
