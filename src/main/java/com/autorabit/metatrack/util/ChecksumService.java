package com.autorabit.metatrack.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Computes SHA-256 checksums over canonical JSON strings.
 * <p>
 * Canonical form: all object keys are sorted alphabetically at every nesting
 * level before serialisation, ensuring that payloads with identical content
 * but different key ordering produce the same checksum.
 * </p>
 */
@Component
@RequiredArgsConstructor
public class ChecksumService {

    /** ObjectMapper configured to sort map keys for canonical serialisation. */
    private final ObjectMapper sortedMapper = new ObjectMapper()
            .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);

    /**
     * Computes the SHA-256 checksum of the canonical (sorted-key) JSON representation
     * of the supplied raw JSON string.
     *
     * @param jsonPayload the raw JSON string whose checksum is to be computed
     * @return a 64-character lowercase hexadecimal SHA-256 digest
     * @throws RuntimeException if the payload cannot be parsed or the digest algorithm is unavailable
     */
    public String computeChecksum(String jsonPayload) {
        try {
            JsonNode node     = sortedMapper.readTree(jsonPayload);
            String canonical  = sortedMapper.writeValueAsString(node);
            byte[] hashBytes  = sha256(canonical.getBytes(StandardCharsets.UTF_8));
            return hexEncode(hashBytes);
        } catch (Exception e) {
            throw new RuntimeException("Failed to compute checksum for payload", e);
        }
    }

    /**
     * Computes the SHA-256 checksum of a {@link JsonNode} directly.
     *
     * @param node the pre-parsed JSON node
     * @return a 64-character lowercase hexadecimal SHA-256 digest
     */
    public String computeChecksum(JsonNode node) {
        try {
            String canonical = sortedMapper.writeValueAsString(node);
            byte[] hashBytes = sha256(canonical.getBytes(StandardCharsets.UTF_8));
            return hexEncode(hashBytes);
        } catch (Exception e) {
            throw new RuntimeException("Failed to compute checksum for JsonNode", e);
        }
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    /**
     * Applies the SHA-256 digest algorithm to the supplied byte array.
     *
     * @param data the raw bytes to hash
     * @return the 32-byte SHA-256 digest
     */
    private byte[] sha256(byte[] data) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(data);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is guaranteed present in all JVMs — this branch is unreachable
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }

    /**
     * Encodes a byte array to a lowercase hexadecimal string.
     *
     * @param bytes the bytes to encode
     * @return the hex string representation
     */
    private String hexEncode(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
