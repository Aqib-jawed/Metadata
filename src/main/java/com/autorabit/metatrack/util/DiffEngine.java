package com.autorabit.metatrack.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.NullNode;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Recursively diffs two {@link JsonNode} objects (arbitrary JSON payloads) and
 * produces a {@link DiffResult} containing one {@link DiffEntry} per changed path.
 *
 * <p>Algorithm summary:
 * <ol>
 *   <li>Walk every field of the baseline ({@code from}) node.</li>
 *   <li>If the field is absent in the target ({@code to}) → {@link ChangeType#REMOVED}.</li>
 *   <li>If both sides are {@link com.fasterxml.jackson.databind.node.ObjectNode}s, recurse.</li>
 *   <li>If both sides are arrays, compare element-by-element by index.</li>
 *   <li>Otherwise compare serialised values; unequal → {@link ChangeType#MODIFIED}.</li>
 *   <li>Walk every field of the target node; fields absent in baseline → {@link ChangeType#ADDED}.</li>
 * </ol>
 * </p>
 */
@Component
public class DiffEngine {

    /**
     * Computes the diff between two JSON payloads.
     *
     * @param from the baseline {@link JsonNode}
     * @param to   the target {@link JsonNode}
     * @return a {@link DiffResult} containing all detected changes
     */
    public DiffResult diff(JsonNode from, JsonNode to) {
        List<DiffEntry> entries = new ArrayList<>();
        diffNodes(from, to, "", entries);
        return DiffResult.builder().entries(entries).build();
    }

    // -----------------------------------------------------------------------
    // Core recursive logic
    // -----------------------------------------------------------------------

    /**
     * Recursively compares two {@link JsonNode} instances at a given dot-notation path
     * and appends any detected differences to {@code entries}.
     *
     * @param from    the baseline node (may be {@code null} or {@link NullNode})
     * @param to      the target node (may be {@code null} or {@link NullNode})
     * @param path    the dot-notation path accumulated so far
     * @param entries the mutable list to append {@link DiffEntry} items to
     */
    private void diffNodes(JsonNode from, JsonNode to, String path, List<DiffEntry> entries) {
        // Normalise nulls to NullNode for uniform handling
        JsonNode safeFrom = (from == null) ? NullNode.getInstance() : from;
        JsonNode safeTo   = (to   == null) ? NullNode.getInstance() : to;

        // Both are object nodes → recurse field-by-field
        if (safeFrom.isObject() && safeTo.isObject()) {
            diffObjectNodes(safeFrom, safeTo, path, entries);
            return;
        }

        // Both are array nodes → compare element by element
        if (safeFrom.isArray() && safeTo.isArray()) {
            diffArrayNodes(safeFrom, safeTo, path, entries);
            return;
        }

        // Scalar comparison (or type mismatch — treat as modified)
        String fromStr = nodeToString(safeFrom);
        String toStr   = nodeToString(safeTo);

        if (!fromStr.equals(toStr)) {
            entries.add(DiffEntry.builder()
                    .path(path)
                    .changeType(ChangeType.MODIFIED)
                    .oldValue(fromStr)
                    .newValue(toStr)
                    .build());
        }
    }

    /**
     * Compares two JSON object nodes field-by-field, recursing into nested objects.
     */
    private void diffObjectNodes(JsonNode from, JsonNode to, String path, List<DiffEntry> entries) {
        // Iterate fields present in the baseline
        Iterator<Map.Entry<String, JsonNode>> fromFields = from.fields();
        while (fromFields.hasNext()) {
            Map.Entry<String, JsonNode> entry = fromFields.next();
            String fieldName  = entry.getKey();
            JsonNode fromChild = entry.getValue();
            String childPath  = buildPath(path, fieldName);

            if (!to.has(fieldName)) {
                // Field removed in target
                entries.add(DiffEntry.builder()
                        .path(childPath)
                        .changeType(ChangeType.REMOVED)
                        .oldValue(nodeToString(fromChild))
                        .newValue(null)
                        .build());
            } else {
                // Field exists in both — recurse
                diffNodes(fromChild, to.get(fieldName), childPath, entries);
            }
        }

        // Find fields present in target but absent in baseline
        Iterator<Map.Entry<String, JsonNode>> toFields = to.fields();
        while (toFields.hasNext()) {
            Map.Entry<String, JsonNode> entry = toFields.next();
            String fieldName = entry.getKey();
            if (!from.has(fieldName)) {
                String childPath = buildPath(path, fieldName);
                entries.add(DiffEntry.builder()
                        .path(childPath)
                        .changeType(ChangeType.ADDED)
                        .oldValue(null)
                        .newValue(nodeToString(entry.getValue()))
                        .build());
            }
        }
    }

    /**
     * Compares two JSON array nodes element-by-element by index.
     * Elements beyond the shorter array's length are treated as additions or removals.
     */
    private void diffArrayNodes(JsonNode from, JsonNode to, String path, List<DiffEntry> entries) {
        int maxLen = Math.max(from.size(), to.size());

        for (int i = 0; i < maxLen; i++) {
            String indexedPath = path + "[" + i + "]";

            if (i >= from.size()) {
                // New element added at this index
                entries.add(DiffEntry.builder()
                        .path(indexedPath)
                        .changeType(ChangeType.ADDED)
                        .oldValue(null)
                        .newValue(nodeToString(to.get(i)))
                        .build());
            } else if (i >= to.size()) {
                // Element removed at this index
                entries.add(DiffEntry.builder()
                        .path(indexedPath)
                        .changeType(ChangeType.REMOVED)
                        .oldValue(nodeToString(from.get(i)))
                        .newValue(null)
                        .build());
            } else {
                // Both have an element at this index — recurse
                diffNodes(from.get(i), to.get(i), indexedPath, entries);
            }
        }
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    /**
     * Serialises a {@link JsonNode} to a compact string representation.
     * Handles {@link NullNode} and {@code null} gracefully.
     *
     * @param node the node to serialise
     * @return the node's string representation, or {@code "null"}
     */
    private String nodeToString(JsonNode node) {
        if (node == null || node.isNull()) {
            return "null";
        }
        // For text nodes strip outer quotes for readability
        if (node.isTextual()) {
            return node.asText();
        }
        return node.toString();
    }

    /**
     * Builds a dot-notation JSON path from a parent path and a field name.
     *
     * @param parent    the accumulated parent path (may be empty for root-level fields)
     * @param fieldName the current field name to append
     * @return the combined path, e.g. {@code "fields.apiName"}
     */
    private String buildPath(String parent, String fieldName) {
        return parent.isEmpty() ? fieldName : parent + "." + fieldName;
    }
}
