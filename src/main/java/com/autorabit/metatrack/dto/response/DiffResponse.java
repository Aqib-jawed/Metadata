package com.autorabit.metatrack.dto.response;

import com.autorabit.metatrack.util.DiffEntry;

import java.util.List;

/**
 * Response body for diff operations, containing the full list of detected changes
 * between two versions of a metadata object.
 *
 * @param fromVersion  the baseline version number
 * @param toVersion    the target version number
 * @param totalChanges the number of field-level differences detected
 * @param changes      ordered list of {@link DiffEntry} items
 */
public record DiffResponse(
        Integer fromVersion,
        Integer toVersion,
        Integer totalChanges,
        List<DiffEntry> changes
) {}
