package com.autorabit.metatrack.service;

import com.autorabit.metatrack.dto.request.CreateMetadataRequest;
import com.autorabit.metatrack.dto.request.UpdateMetadataRequest;
import com.autorabit.metatrack.dto.response.MetadataObjectDetailResponse;
import com.autorabit.metatrack.entity.MetadataObject;
import com.autorabit.metatrack.entity.MetadataVersion;
import com.autorabit.metatrack.exception.ChecksumConflictException;
import com.autorabit.metatrack.repository.MetadataObjectRepository;
import com.autorabit.metatrack.repository.MetadataVersionRepository;
import com.autorabit.metatrack.service.impl.MetadataServiceImpl;
import com.autorabit.metatrack.util.ChecksumService;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link MetadataServiceImpl} using Mockito.
 * All external collaborators (repositories, checksum service) are mocked.
 */
@ExtendWith(MockitoExtension.class)
class MetadataServiceTest {

    @Mock private MetadataObjectRepository objectRepository;
    @Mock private MetadataVersionRepository versionRepository;
    @Mock private ChecksumService checksumService;

    // Real ObjectMapper — no reason to mock JSON parsing
    private final ObjectMapper objectMapper = new ObjectMapper();

    private MetadataServiceImpl metadataService;

    private static final String NAMESPACE = "salesforce";
    private static final String TYPE      = "FieldDefinition";
    private static final String NAME      = "Account.Rating";
    private static final String PAYLOAD   = "{\"apiName\":\"Rating\",\"dataType\":\"Picklist\"}";
    private static final String CHECKSUM  = "abc123checksum";
    private static final String USERNAME  = "testuser";

    @BeforeEach
    void setUp() {
        metadataService = new MetadataServiceImpl(
                objectRepository, versionRepository, checksumService, objectMapper);
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private MetadataObject buildObject(UUID id) {
        return MetadataObject.builder()
                .id(id)
                .namespace(NAMESPACE)
                .type(TYPE)
                .name(NAME)
                .createdBy(USERNAME)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .isActive(true)
                .build();
    }

    private MetadataVersion buildVersion(MetadataObject obj, int number, String checksum) {
        return MetadataVersion.builder()
                .id(UUID.randomUUID())
                .metadataObject(obj)
                .versionNumber(number)
                .payload(PAYLOAD)
                .checksum(checksum)
                .createdBy(USERNAME)
                .createdAt(LocalDateTime.now())
                .isRollback(false)
                .build();
    }

    // -----------------------------------------------------------------------
    // Tests
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("createMetadata should persist the object and version 1")
    void testCreateMetadataCreatesVersionOne() {
        UUID objectId = UUID.randomUUID();
        MetadataObject saved = buildObject(objectId);

        when(checksumService.computeChecksum(PAYLOAD)).thenReturn(CHECKSUM);
        when(objectRepository.save(any(MetadataObject.class))).thenReturn(saved);
        when(versionRepository.save(any(MetadataVersion.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        CreateMetadataRequest request = new CreateMetadataRequest(
                NAMESPACE, TYPE, NAME, "A test field", PAYLOAD, "Initial version");

        MetadataObjectDetailResponse response = metadataService.createMetadata(request, USERNAME);

        // Object was persisted
        verify(objectRepository, times(1)).save(any(MetadataObject.class));

        // Version was persisted
        ArgumentCaptor<MetadataVersion> versionCaptor = ArgumentCaptor.forClass(MetadataVersion.class);
        verify(versionRepository, times(1)).save(versionCaptor.capture());

        MetadataVersion capturedVersion = versionCaptor.getValue();
        assertThat(capturedVersion.getVersionNumber()).isEqualTo(1);
        assertThat(capturedVersion.getChecksum()).isEqualTo(CHECKSUM);
        assertThat(capturedVersion.getCreatedBy()).isEqualTo(USERNAME);
        assertThat(capturedVersion.getIsRollback()).isFalse();

        // Response reflects version 1
        assertThat(response.latestVersion()).isEqualTo(1);
        assertThat(response.namespace()).isEqualTo(NAMESPACE);
    }

    @Test
    @DisplayName("updateMetadata should increment the version number")
    void testUpdateMetadataIncrementsVersion() {
        UUID objectId = UUID.randomUUID();
        MetadataObject object = buildObject(objectId);
        MetadataVersion currentLatest = buildVersion(object, 3, "old-checksum");

        String newPayload  = "{\"apiName\":\"Rating\",\"dataType\":\"Picklist\",\"required\":true}";
        String newChecksum = "new-checksum-different";

        when(objectRepository.findByNamespaceAndTypeAndNameAndIsActiveTrue(NAMESPACE, TYPE, NAME))
                .thenReturn(Optional.of(object));
        when(versionRepository.findFirstByMetadataObject_IdOrderByVersionNumberDesc(objectId))
                .thenReturn(Optional.of(currentLatest));
        when(checksumService.computeChecksum(newPayload)).thenReturn(newChecksum);
        when(versionRepository.findNextVersionNumber(objectId)).thenReturn(4);
        when(versionRepository.save(any(MetadataVersion.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(objectRepository.save(any(MetadataObject.class))).thenReturn(object);

        UpdateMetadataRequest request = new UpdateMetadataRequest(newPayload, "Added required flag");
        MetadataObjectDetailResponse response =
                metadataService.updateMetadata(NAMESPACE, TYPE, NAME, request, USERNAME);

        ArgumentCaptor<MetadataVersion> captor = ArgumentCaptor.forClass(MetadataVersion.class);
        verify(versionRepository).save(captor.capture());

        assertThat(captor.getValue().getVersionNumber()).isEqualTo(4);
        assertThat(response.latestVersion()).isEqualTo(4);
    }

    @Test
    @DisplayName("updateMetadata with identical payload should throw ChecksumConflictException")
    void testUpdateWithIdenticalPayloadThrowsChecksumConflict() {
        UUID objectId = UUID.randomUUID();
        MetadataObject object = buildObject(objectId);
        MetadataVersion currentLatest = buildVersion(object, 2, CHECKSUM);

        when(objectRepository.findByNamespaceAndTypeAndNameAndIsActiveTrue(NAMESPACE, TYPE, NAME))
                .thenReturn(Optional.of(object));
        when(versionRepository.findFirstByMetadataObject_IdOrderByVersionNumberDesc(objectId))
                .thenReturn(Optional.of(currentLatest));
        // New payload produces the same checksum as the current version
        when(checksumService.computeChecksum(PAYLOAD)).thenReturn(CHECKSUM);

        UpdateMetadataRequest request = new UpdateMetadataRequest(PAYLOAD, "No real change");

        assertThatThrownBy(() ->
                metadataService.updateMetadata(NAMESPACE, TYPE, NAME, request, USERNAME))
                .isInstanceOf(ChecksumConflictException.class)
                .hasMessageContaining("No changes detected")
                .hasMessageContaining("version 2");

        // No new version should have been persisted
        verify(versionRepository, never()).save(any());
    }

    @Test
    @DisplayName("deleteMetadata should set isActive=false without removing the record")
    void testSoftDeleteSetsIsActiveFalse() {
        UUID objectId = UUID.randomUUID();
        MetadataObject object = buildObject(objectId);

        when(objectRepository.findByNamespaceAndTypeAndNameAndIsActiveTrue(NAMESPACE, TYPE, NAME))
                .thenReturn(Optional.of(object));
        when(objectRepository.save(any(MetadataObject.class))).thenReturn(object);

        metadataService.deleteMetadata(NAMESPACE, TYPE, NAME);

        ArgumentCaptor<MetadataObject> captor = ArgumentCaptor.forClass(MetadataObject.class);
        verify(objectRepository).save(captor.capture());

        assertThat(captor.getValue().getIsActive()).isFalse();
    }

    @Test
    @DisplayName("getMetadata should return the highest version number for the object")
    void testGetLatestReturnsHighestVersionNumber() {
        UUID objectId = UUID.randomUUID();
        MetadataObject object = buildObject(objectId);
        MetadataVersion latestVersion = buildVersion(object, 7, CHECKSUM);

        when(objectRepository.findByNamespaceAndTypeAndNameAndIsActiveTrue(NAMESPACE, TYPE, NAME))
                .thenReturn(Optional.of(object));
        when(versionRepository.findFirstByMetadataObject_IdOrderByVersionNumberDesc(objectId))
                .thenReturn(Optional.of(latestVersion));

        MetadataObjectDetailResponse response = metadataService.getMetadata(NAMESPACE, TYPE, NAME);

        assertThat(response.latestVersion()).isEqualTo(7);
        assertThat(response.checksum()).isEqualTo(CHECKSUM);
    }
}
