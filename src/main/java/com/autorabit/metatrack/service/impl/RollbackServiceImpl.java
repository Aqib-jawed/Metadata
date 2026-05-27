package com.autorabit.metatrack.service.impl;

import com.autorabit.metatrack.dto.request.RollbackRequest;
import com.autorabit.metatrack.dto.response.VersionResponse;
import com.autorabit.metatrack.entity.MetadataObject;
import com.autorabit.metatrack.entity.MetadataVersion;
import com.autorabit.metatrack.exception.InvalidVersionException;
import com.autorabit.metatrack.repository.MetadataVersionRepository;
import com.autorabit.metatrack.service.RollbackService;
import com.autorabit.metatrack.util.ChecksumService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Default implementation of {@link RollbackService}.
 * <p>
 * Creates a new, append-only version whose payload mirrors the requested historical
 * version. The original version records are never modified.
 * </p>
 */
@Service
@RequiredArgsConstructor
public class RollbackServiceImpl implements RollbackService {

    private final MetadataServiceImpl metadataService;
    private final MetadataVersionRepository versionRepository;
    private final ChecksumService checksumService;

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public VersionResponse rollback(
            String namespace, String type, String name,
            RollbackRequest request, String performedBy) {

        MetadataObject object = metadataService.requireActiveObject(namespace, type, name);

        // Resolve the target historical version
        int targetVersionNumber = request.targetVersion();
        MetadataVersion targetVersion = versionRepository
                .findByMetadataObject_IdAndVersionNumber(object.getId(), targetVersionNumber)
                .orElseThrow(() -> new InvalidVersionException(
                        "Version " + targetVersionNumber + " not found for "
                                + namespace + "/" + type + "/" + name));

        // Build the human-readable summary
        String reason       = StringUtils.hasText(request.reason()) ? request.reason() : "No reason provided";
        String changeSummary = "Rollback to version " + targetVersionNumber + ": " + reason;

        // Compute next version number
        int nextVersionNumber = versionRepository.findNextVersionNumber(object.getId());

        // Build and persist the new rollback version
        MetadataVersion rollbackVersion = MetadataVersion.builder()
                .metadataObject(object)
                .versionNumber(nextVersionNumber)
                .payload(targetVersion.getPayload())
                .checksum(checksumService.computeChecksum(targetVersion.getPayload()))
                .changeSummary(changeSummary)
                .createdBy(performedBy)
                .isRollback(true)
                .rollbackFrom(targetVersionNumber)
                .build();

        rollbackVersion = versionRepository.save(rollbackVersion);

        return metadataService.toVersionResponse(rollbackVersion, true);
    }
}
