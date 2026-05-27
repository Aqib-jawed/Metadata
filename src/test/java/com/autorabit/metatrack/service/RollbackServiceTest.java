package com.autorabit.metatrack.service;

import com.autorabit.metatrack.dto.request.RollbackRequest;
import com.autorabit.metatrack.dto.response.VersionResponse;
import com.autorabit.metatrack.entity.MetadataObject;
import com.autorabit.metatrack.entity.MetadataVersion;
import com.autorabit.metatrack.exception.InvalidVersionException;
import com.autorabit.metatrack.repository.MetadataVersionRepository;
import com.autorabit.metatrack.service.impl.MetadataServiceImpl;
import com.autorabit.metatrack.service.impl.RollbackServiceImpl;
import com.autorabit.metatrack.util.ChecksumService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link RollbackServiceImpl} using Mockito.
 */
@ExtendWith(MockitoExtension.class)
class RollbackServiceTest {

    @Mock private MetadataServiceImpl metadataService;
    @Mock private MetadataVersionRepository versionRepository;
    @Mock private ChecksumService checksumService;

    private RollbackServiceImpl rollbackService;

    private static final String NAMESPACE = "salesforce";
    private static final String TYPE      = "WorkflowRule";
    private static final String NAME      = "Lead.AutoAssign";
    private static final String USERNAME  = "admin";
    private static final String PAYLOAD_V2 = "{\"active\":true,\"name\":\"Lead.AutoAssign\"}";
    private static final String CHECKSUM   = "rollback-checksum-xyz";

    @BeforeEach
    void setUp() {
        rollbackService = new RollbackServiceImpl(metadataService, versionRepository, checksumService);
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private MetadataObject buildObject() {
        return MetadataObject.builder()
                .id(UUID.randomUUID())
                .namespace(NAMESPACE)
                .type(TYPE)
                .name(NAME)
                .createdBy(USERNAME)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .isActive(true)
                .build();
    }

    private MetadataVersion buildVersion(MetadataObject obj, int number, boolean isRollback, Integer rollbackFrom) {
        return MetadataVersion.builder()
                .id(UUID.randomUUID())
                .metadataObject(obj)
                .versionNumber(number)
                .payload(PAYLOAD_V2)
                .checksum(CHECKSUM)
                .createdBy(USERNAME)
                .createdAt(LocalDateTime.now())
                .isRollback(isRollback)
                .rollbackFrom(rollbackFrom)
                .build();
    }

    // -----------------------------------------------------------------------
    // Tests
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("rollback should create a brand-new version with the target payload")
    void testRollbackCreatesNewVersion() {
        MetadataObject object = buildObject();
        MetadataVersion targetV2 = buildVersion(object, 2, false, null);

        when(metadataService.requireActiveObject(NAMESPACE, TYPE, NAME)).thenReturn(object);
        when(versionRepository.findByMetadataObject_IdAndVersionNumber(object.getId(), 2))
                .thenReturn(Optional.of(targetV2));
        when(versionRepository.findNextVersionNumber(object.getId())).thenReturn(5);
        when(checksumService.computeChecksum(PAYLOAD_V2)).thenReturn(CHECKSUM);
        when(versionRepository.save(any(MetadataVersion.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(metadataService.toVersionResponse(any(), eq(true)))
                .thenAnswer(inv -> {
                    MetadataVersion v = inv.getArgument(0);
                    return new VersionResponse(v.getId(), object.getId(),
                            v.getVersionNumber(), null, v.getChecksum(),
                            v.getChangeSummary(), USERNAME, LocalDateTime.now(),
                            v.getIsRollback(), v.getRollbackFrom());
                });

        RollbackRequest request = new RollbackRequest(2, "Revert bad deploy");
        VersionResponse response = rollbackService.rollback(NAMESPACE, TYPE, NAME, request, USERNAME);

        ArgumentCaptor<MetadataVersion> captor = ArgumentCaptor.forClass(MetadataVersion.class);
        verify(versionRepository).save(captor.capture());
        MetadataVersion saved = captor.getValue();

        // A new version was created (version 5)
        assertThat(saved.getVersionNumber()).isEqualTo(5);
        // Payload mirrors the target version
        assertThat(saved.getPayload()).isEqualTo(PAYLOAD_V2);
    }

    @Test
    @DisplayName("rollback version should have isRollback=true and rollbackFrom set")
    void testRollbackSetsIsRollbackTrue() {
        MetadataObject object = buildObject();
        MetadataVersion targetV2 = buildVersion(object, 2, false, null);

        when(metadataService.requireActiveObject(NAMESPACE, TYPE, NAME)).thenReturn(object);
        when(versionRepository.findByMetadataObject_IdAndVersionNumber(object.getId(), 2))
                .thenReturn(Optional.of(targetV2));
        when(versionRepository.findNextVersionNumber(object.getId())).thenReturn(3);
        when(checksumService.computeChecksum(PAYLOAD_V2)).thenReturn(CHECKSUM);
        when(versionRepository.save(any(MetadataVersion.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(metadataService.toVersionResponse(any(), eq(true)))
                .thenReturn(new VersionResponse(UUID.randomUUID(), object.getId(),
                        3, null, CHECKSUM, "Rollback to version 2: reason",
                        USERNAME, LocalDateTime.now(), true, 2));

        RollbackRequest request = new RollbackRequest(2, "reason");
        rollbackService.rollback(NAMESPACE, TYPE, NAME, request, USERNAME);

        ArgumentCaptor<MetadataVersion> captor = ArgumentCaptor.forClass(MetadataVersion.class);
        verify(versionRepository).save(captor.capture());
        MetadataVersion saved = captor.getValue();

        assertThat(saved.getIsRollback()).isTrue();
        assertThat(saved.getRollbackFrom()).isEqualTo(2);
        assertThat(saved.getChangeSummary()).contains("Rollback to version 2");
    }

    @Test
    @DisplayName("rollback to a non-existent version should throw InvalidVersionException")
    void testRollbackToNonExistentVersionThrows() {
        MetadataObject object = buildObject();

        when(metadataService.requireActiveObject(NAMESPACE, TYPE, NAME)).thenReturn(object);
        when(versionRepository.findByMetadataObject_IdAndVersionNumber(object.getId(), 99))
                .thenReturn(Optional.empty());

        RollbackRequest request = new RollbackRequest(99, "Nonexistent version");

        assertThatThrownBy(() ->
                rollbackService.rollback(NAMESPACE, TYPE, NAME, request, USERNAME))
                .isInstanceOf(InvalidVersionException.class)
                .hasMessageContaining("Version 99 not found");

        verify(versionRepository, never()).save(any());
    }

    @Test
    @DisplayName("version history should be preserved (not mutated) after a rollback")
    void testHistoryPreservedAfterRollback() {
        MetadataObject object = buildObject();
        // Simulate 3 existing versions
        MetadataVersion v1 = buildVersion(object, 1, false, null);
        MetadataVersion v2 = buildVersion(object, 2, false, null);
        MetadataVersion v3 = buildVersion(object, 3, false, null);

        when(metadataService.requireActiveObject(NAMESPACE, TYPE, NAME)).thenReturn(object);
        when(versionRepository.findByMetadataObject_IdAndVersionNumber(object.getId(), 1))
                .thenReturn(Optional.of(v1));
        when(versionRepository.findNextVersionNumber(object.getId())).thenReturn(4);
        when(checksumService.computeChecksum(any())).thenReturn(CHECKSUM);
        when(versionRepository.save(any(MetadataVersion.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(metadataService.toVersionResponse(any(), eq(true)))
                .thenReturn(new VersionResponse(UUID.randomUUID(), object.getId(),
                        4, null, CHECKSUM, "Rollback to version 1: test",
                        USERNAME, LocalDateTime.now(), true, 1));

        RollbackRequest request = new RollbackRequest(1, "test");
        rollbackService.rollback(NAMESPACE, TYPE, NAME, request, USERNAME);

        // Only save (insert) was called — never delete or update
        verify(versionRepository, times(1)).save(any());
        verify(versionRepository, never()).delete(any());
        verify(versionRepository, never()).deleteById(any());

        // The existing versions were not modified
        assertThat(v1.getVersionNumber()).isEqualTo(1);
        assertThat(v2.getVersionNumber()).isEqualTo(2);
        assertThat(v3.getVersionNumber()).isEqualTo(3);
    }
}
