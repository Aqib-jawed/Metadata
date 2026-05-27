package com.autorabit.metatrack.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures the application-wide Jackson {@link ObjectMapper}.
 * <p>
 * Registers the {@code JavaTimeModule} so that {@link java.time.LocalDateTime}
 * and related types serialise to ISO-8601 strings rather than numeric arrays.
 * </p>
 */
@Configuration
public class JacksonConfig {

    /**
     * Provides a shared {@link ObjectMapper} bean with Java Time support enabled.
     *
     * @return the configured mapper
     */
    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }
}
