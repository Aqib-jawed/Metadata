package com.autorabit.metatrack.service.impl;

import com.autorabit.metatrack.dto.response.DiffResponse;
import com.autorabit.metatrack.entity.DiffCache;
import com.autorabit.metatrack.entity.MetadataObject;
import com.autorabit.metatrack.entity.MetadataVersion;
import com.autorabit.metatrack.exception.InvalidVersionException;
import com.autorabit.metatrack.repository.DiffCacheRepository;
import com.autorabit.metatrack.repository.MetadataVersionRepository;
import com.autorabit.metatrack.service.DiffService;
import com.autorabit.metatrack.util.DiffEngine;
import com.autorabit.metatrack.util.DiffEntry;
import com.autorabit.metatrack.util.DiffResult;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Default implementation of {@link DiffService}.
 * <p>
 * On a cache miss: parses both version payloads, runs the {@link DiffEngine},
 * serialises the result, and stores it in the {@code diff_cache} table.
 * Subsequent calls for the same (objectId, from, to) triple return the cached result.
 * </p>
 */
@Service
@RequiredArgsConstructor
public class DiffServiceImpl implements DiffService {

    private final MetadataServiceImpl metadataService;
    private final MetadataVersionRepository versionRepository;
    private final DiffCacheRepository diffCacheRepository;
    private final DiffEngine diffEngine;
    private final ObjectMapper objectMapper;

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public DiffResponse computeDiff(
            String namespace, String type, String name,
            int fromVersion, int toVersion) {

        MetadataObject object = metadataService.requireActiveObject(namespace, type, name);

        // Check cache first
        Optional<DiffCache> cached = diffCacheRepository.findByObjectIdAndVersionFromAndVersionTo(
                object.getId(), fromVersion, toVersion);

        if (cached.isPresent()) {
            return deserialiseCachedDiff(cached.get(), fromVersion, toVersion);
        }

        // Resolve both versions
        MetadataVersion vFrom = versionRepository
                .findByMetadataObject_IdAndVersionNumber(object.getId(), fromVersion)
                .orElseThrow(() -> new InvalidVersionException(
                        "Version " + fromVersion + " not found for " + namespace + "/" + type + "/" + name));

        MetadataVersion vTo = versionRepository
                .findByMetadataObject_IdAndVersionNumber(object.getId(), toVersion)
                .orElseThrow(() -> new InvalidVersionException(
                        "Version " + toVersion + " not found for " + namespace + "/" + type + "/" + name));

        // Parse payloads and compute diff
        JsonNode fromNode = parsePayload(vFrom.getPayload(), fromVersion);
        JsonNode toNode   = parsePayload(vTo.getPayload(), toVersion);
        DiffResult result = diffEngine.diff(fromNode, toNode);

        // Persist to cache
        persistCache(object.getId(), fromVersion, toVersion, result);

        return new DiffResponse(fromVersion, toVersion, result.totalChanges(), result.getEntries());
    }

    // -----------------------------------------------------------------------
    // Private helpers
    // -----------------------------------------------------------------------

    /**
     * Serialises a {@link DiffResult} and saves it to the {@code diff_cache} table.
     */
    private void persistCache(java.util.UUID objectId, int from, int to, DiffResult result) {
        try {
            String serialised = objectMapper.writeValueAsString(result.getEntries());
            DiffCache cacheEntry = DiffCache.builder()
                    .objectId(objectId)
                    .versionFrom(from)
                    .versionTo(to)
                    .diffResult(serialised)
                    .build();
            diffCacheRepository.save(cacheEntry);
        } catch (JsonProcessingException e) {
            // Non-fatal: caching failure should not break the response
        }
    }

    /**
     * Deserialises a {@link DiffCache} entry back into a {@link DiffResponse}.
     */
    private DiffResponse deserialiseCachedDiff(DiffCache cache, int from, int to) {
        try {
            List<DiffEntry> entries = objectMapper.readValue(
                    cache.getDiffResult(), new TypeReference<List<DiffEntry>>() {});
            return new DiffResponse(from, to, entries.size(), entries);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to deserialise cached diff result", e);
        }
    }

    /**
     * Parses a raw JSON string into a {@link JsonNode}.
     *
     * @param payload       the raw JSON string
     * @param versionNumber included in the error message for diagnostics
     * @return the parsed node
     */
    private JsonNode parsePayload(String payload, int versionNumber) {
        try {
            return objectMapper.readTree(payload);
        } catch (JsonProcessingException e) {
            throw new InvalidVersionException(
                    "Payload for version " + versionNumber + " is not valid JSON");
        }
    }
}
