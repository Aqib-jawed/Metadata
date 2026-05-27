package com.autorabit.metatrack.engine;

import com.autorabit.metatrack.util.ChangeType;
import com.autorabit.metatrack.util.DiffEngine;
import com.autorabit.metatrack.util.DiffEntry;
import com.autorabit.metatrack.util.DiffResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link DiffEngine}.
 * Covers all supported change types across flat, nested, array, and null scenarios.
 */
class DiffEngineTest {

    private DiffEngine diffEngine;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        diffEngine   = new DiffEngine();
        objectMapper = new ObjectMapper();
    }

    // -----------------------------------------------------------------------
    // Helper
    // -----------------------------------------------------------------------

    private JsonNode parse(String json) throws Exception {
        return objectMapper.readTree(json);
    }

    // -----------------------------------------------------------------------
    // Tests
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("Should detect MODIFIED when a scalar field value changes")
    void testSimpleFieldModification() throws Exception {
        JsonNode from = parse("{\"label\": \"Annual Revenue\"}");
        JsonNode to   = parse("{\"label\": \"Annual Revenue (USD)\"}");

        DiffResult result = diffEngine.diff(from, to);

        assertThat(result.getEntries()).hasSize(1);
        DiffEntry entry = result.getEntries().get(0);
        assertThat(entry.getPath()).isEqualTo("label");
        assertThat(entry.getChangeType()).isEqualTo(ChangeType.MODIFIED);
        assertThat(entry.getOldValue()).isEqualTo("Annual Revenue");
        assertThat(entry.getNewValue()).isEqualTo("Annual Revenue (USD)");
    }

    @Test
    @DisplayName("Should detect ADDED when a field appears in the target but not the baseline")
    void testFieldAdded() throws Exception {
        JsonNode from = parse("{\"apiName\": \"Account\"}");
        JsonNode to   = parse("{\"apiName\": \"Account\", \"trackHistory\": true}");

        DiffResult result = diffEngine.diff(from, to);

        assertThat(result.getEntries()).hasSize(1);
        DiffEntry entry = result.getEntries().get(0);
        assertThat(entry.getPath()).isEqualTo("trackHistory");
        assertThat(entry.getChangeType()).isEqualTo(ChangeType.ADDED);
        assertThat(entry.getOldValue()).isNull();
        assertThat(entry.getNewValue()).isEqualTo("true");
    }

    @Test
    @DisplayName("Should detect REMOVED when a field is absent from the target")
    void testFieldRemoved() throws Exception {
        JsonNode from = parse("{\"apiName\": \"Account\", \"deprecated\": true}");
        JsonNode to   = parse("{\"apiName\": \"Account\"}");

        DiffResult result = diffEngine.diff(from, to);

        assertThat(result.getEntries()).hasSize(1);
        DiffEntry entry = result.getEntries().get(0);
        assertThat(entry.getPath()).isEqualTo("deprecated");
        assertThat(entry.getChangeType()).isEqualTo(ChangeType.REMOVED);
        assertThat(entry.getOldValue()).isEqualTo("true");
        assertThat(entry.getNewValue()).isNull();
    }

    @Test
    @DisplayName("Should recursively detect changes in nested objects using dot-notation paths")
    void testNestedObjectDiff() throws Exception {
        JsonNode from = parse("{\"field\": {\"label\": \"Revenue\", \"required\": false}}");
        JsonNode to   = parse("{\"field\": {\"label\": \"Revenue\", \"required\": true}}");

        DiffResult result = diffEngine.diff(from, to);

        assertThat(result.getEntries()).hasSize(1);
        DiffEntry entry = result.getEntries().get(0);
        assertThat(entry.getPath()).isEqualTo("field.required");
        assertThat(entry.getChangeType()).isEqualTo(ChangeType.MODIFIED);
        assertThat(entry.getOldValue()).isEqualTo("false");
        assertThat(entry.getNewValue()).isEqualTo("true");
    }

    @Test
    @DisplayName("Should return an empty diff when both payloads are identical")
    void testIdenticalPayloadsReturnEmptyDiff() throws Exception {
        String json   = "{\"apiName\": \"Account\", \"label\": \"Account\", \"required\": false}";
        JsonNode from = parse(json);
        JsonNode to   = parse(json);

        DiffResult result = diffEngine.diff(from, to);

        assertThat(result.getEntries()).isEmpty();
        assertThat(result.totalChanges()).isZero();
    }

    @Test
    @DisplayName("Should detect MODIFIED when an array element value changes by index")
    void testArrayElementChange() throws Exception {
        JsonNode from = parse("{\"fields\": [\"Name\", \"Phone\", \"Website\"]}");
        JsonNode to   = parse("{\"fields\": [\"Name\", \"Email\",  \"Website\"]}");

        DiffResult result = diffEngine.diff(from, to);

        assertThat(result.getEntries()).hasSize(1);
        DiffEntry entry = result.getEntries().get(0);
        assertThat(entry.getPath()).isEqualTo("fields[1]");
        assertThat(entry.getChangeType()).isEqualTo(ChangeType.MODIFIED);
        assertThat(entry.getOldValue()).isEqualTo("Phone");
        assertThat(entry.getNewValue()).isEqualTo("Email");
    }

    @Test
    @DisplayName("Should handle null values in payloads without throwing NullPointerException")
    void testNullValueHandling() throws Exception {
        JsonNode from = parse("{\"formula\": null, \"label\": \"Revenue\"}");
        JsonNode to   = parse("{\"formula\": \"SUM(Amount)\", \"label\": \"Revenue\"}");

        DiffResult result = diffEngine.diff(from, to);

        assertThat(result.getEntries()).hasSize(1);
        DiffEntry entry = result.getEntries().get(0);
        assertThat(entry.getPath()).isEqualTo("formula");
        assertThat(entry.getChangeType()).isEqualTo(ChangeType.MODIFIED);
        assertThat(entry.getOldValue()).isEqualTo("null");
        assertThat(entry.getNewValue()).isEqualTo("SUM(Amount)");
    }

    @Test
    @DisplayName("Should detect ADDED entries when the target array is longer than the baseline")
    void testArrayElementAdded() throws Exception {
        JsonNode from = parse("{\"sections\": [\"Info\"]}");
        JsonNode to   = parse("{\"sections\": [\"Info\", \"Audit\"]}");

        DiffResult result = diffEngine.diff(from, to);

        assertThat(result.getEntries()).hasSize(1);
        DiffEntry entry = result.getEntries().get(0);
        assertThat(entry.getPath()).isEqualTo("sections[1]");
        assertThat(entry.getChangeType()).isEqualTo(ChangeType.ADDED);
        assertThat(entry.getOldValue()).isNull();
        assertThat(entry.getNewValue()).isEqualTo("Audit");
    }

    @Test
    @DisplayName("Should detect REMOVED entries when the target array is shorter than the baseline")
    void testArrayElementRemoved() throws Exception {
        JsonNode from = parse("{\"sections\": [\"Info\", \"Audit\"]}");
        JsonNode to   = parse("{\"sections\": [\"Info\"]}");

        DiffResult result = diffEngine.diff(from, to);

        assertThat(result.getEntries()).hasSize(1);
        DiffEntry entry = result.getEntries().get(0);
        assertThat(entry.getPath()).isEqualTo("sections[1]");
        assertThat(entry.getChangeType()).isEqualTo(ChangeType.REMOVED);
        assertThat(entry.getOldValue()).isEqualTo("Audit");
        assertThat(entry.getNewValue()).isNull();
    }
}
