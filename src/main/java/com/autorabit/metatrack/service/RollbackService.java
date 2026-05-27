package com.autorabit.metatrack.service;

import com.autorabit.metatrack.dto.request.RollbackRequest;
import com.autorabit.metatrack.dto.response.VersionResponse;

/**
 * Service interface for rolling back a metadata object to a previous version.
 * <p>
 * Rollbacks <em>never</em> mutate existing version history. Instead, a new version
 * is created whose payload is a copy of the target version's payload.
 * </p>
 */
public interface RollbackService {

    /**
     * Rolls a metadata object back to the payload of a specified historical version.
     *
     * @param namespace   the namespace segment
     * @param type        the type segment
     * @param name        the name segment
     * @param request     the rollback parameters (targetVersion, reason)
     * @param performedBy the username of the authenticated principal
     * @return the newly created {@link VersionResponse} that restores the target payload
     * @throws com.autorabit.metatrack.exception.ResourceNotFoundException if the object is not found
     * @throws com.autorabit.metatrack.exception.InvalidVersionException   if the target version does not exist
     */
    VersionResponse rollback(
            String namespace, String type, String name,
            RollbackRequest request, String performedBy);
}
