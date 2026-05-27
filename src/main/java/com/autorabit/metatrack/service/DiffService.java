package com.autorabit.metatrack.service;

import com.autorabit.metatrack.dto.response.DiffResponse;

/**
 * Service interface for computing and caching diffs between two versions of a
 * metadata object.
 */
public interface DiffService {

    /**
     * Returns the diff between {@code fromVersion} and {@code toVersion} of the
     * specified metadata object. Checks the cache first; computes and persists the
     * result on a cache miss.
     *
     * @param namespace   the namespace segment
     * @param type        the type segment
     * @param name        the name segment
     * @param fromVersion the baseline version number
     * @param toVersion   the target version number
     * @return the {@link DiffResponse} containing all detected changes
     * @throws com.autorabit.metatrack.exception.ResourceNotFoundException if the object is not found
     * @throws com.autorabit.metatrack.exception.InvalidVersionException   if either version does not exist
     */
    DiffResponse computeDiff(String namespace, String type, String name, int fromVersion, int toVersion);
}
