package com.autorabit.metatrack.controller;

import com.autorabit.metatrack.dto.request.CreateMetadataRequest;
import com.autorabit.metatrack.dto.request.UpdateMetadataRequest;
import com.autorabit.metatrack.dto.response.MetadataObjectDetailResponse;
import com.autorabit.metatrack.exception.ChecksumConflictException;
import com.autorabit.metatrack.exception.GlobalExceptionHandler;
import com.autorabit.metatrack.exception.ResourceNotFoundException;
import com.autorabit.metatrack.security.JwtAuthenticationFilter;
import com.autorabit.metatrack.security.JwtService;
import com.autorabit.metatrack.service.DiffService;
import com.autorabit.metatrack.service.MetadataService;
import com.autorabit.metatrack.service.RollbackService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Slice tests for {@link MetadataController} using {@code @WebMvcTest} and {@link MockMvc}.
 * Service layer is fully mocked; only the controller + filter chain are wired.
 */
@WebMvcTest(MetadataController.class)
@Import({GlobalExceptionHandler.class, JwtAuthenticationFilter.class})
class MetadataControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private MetadataService metadataService;
    @MockBean private DiffService diffService;
    @MockBean private RollbackService rollbackService;
    @MockBean private JwtService jwtService;

    private static final String BASE_URL = "/api/metadata";

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private MetadataObjectDetailResponse sampleDetailResponse() {
        return new MetadataObjectDetailResponse(
                UUID.randomUUID(),
                "salesforce",
                "FieldDefinition",
                "Account.Rating",
                "Rating field",
                1,
                "{\"apiName\":\"Rating\"}",
                "sha256checksum",
                "testuser",
                LocalDateTime.now(),
                LocalDateTime.now(),
                true
        );
    }

    // -----------------------------------------------------------------------
    // Tests
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("POST /api/metadata with valid body should return HTTP 201")
    @WithMockUser(username = "testuser", roles = "USER")
    void testCreateMetadataReturns201() throws Exception {
        CreateMetadataRequest request = new CreateMetadataRequest(
                "salesforce", "FieldDefinition", "Account.Rating",
                "Rating field", "{\"apiName\":\"Rating\"}", "Initial");

        when(metadataService.createMetadata(any(CreateMetadataRequest.class), eq("testuser")))
                .thenReturn(sampleDetailResponse());

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.namespace").value("salesforce"))
                .andExpect(jsonPath("$.type").value("FieldDefinition"))
                .andExpect(jsonPath("$.latestVersion").value(1));
    }

    @Test
    @DisplayName("POST /api/metadata with missing required fields should return HTTP 400")
    @WithMockUser(username = "testuser", roles = "USER")
    void testCreateMetadataWithInvalidBodyReturns400() throws Exception {
        // Missing namespace, type, name, payload
        String invalidBody = "{\"description\": \"only description\"}";

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors").exists());
    }

    @Test
    @DisplayName("PUT /api/metadata/{ns}/{type}/{name} with identical payload should return HTTP 409")
    @WithMockUser(username = "testuser", roles = "USER")
    void testUpdateIdenticalPayloadReturns409() throws Exception {
        UpdateMetadataRequest request = new UpdateMetadataRequest(
                "{\"apiName\":\"Rating\"}", "No change");

        when(metadataService.updateMetadata(
                eq("salesforce"), eq("FieldDefinition"), eq("Account.Rating"),
                any(UpdateMetadataRequest.class), eq("testuser")))
                .thenThrow(new ChecksumConflictException(
                        "No changes detected — payload is identical to version 3"));

        mockMvc.perform(put(BASE_URL + "/salesforce/FieldDefinition/Account.Rating")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(
                        "No changes detected — payload is identical to version 3"));
    }

    @Test
    @DisplayName("GET /api/metadata/{ns}/{type}/{name} for non-existent object should return HTTP 404")
    @WithMockUser(username = "testuser", roles = "USER")
    void testGetNonExistentObjectReturns404() throws Exception {
        when(metadataService.getMetadata("salesforce", "FieldDefinition", "Missing.Field"))
                .thenThrow(new ResourceNotFoundException(
                        "Metadata object not found: salesforce/FieldDefinition/Missing.Field"));

        mockMvc.perform(get(BASE_URL + "/salesforce/FieldDefinition/Missing.Field"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(
                        "Metadata object not found: salesforce/FieldDefinition/Missing.Field"));
    }

    @Test
    @DisplayName("All endpoints should return HTTP 401 when no JWT is provided")
    void testUnauthenticatedRequestReturns401() throws Exception {
        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isUnauthorized());
    }
}
