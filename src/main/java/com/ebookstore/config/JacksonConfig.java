package com.ebookstore.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Jackson serialisation configuration.
 *
 * <ul>
 *   <li>Registers {@link JavaTimeModule} so that {@code Instant}, {@code LocalDate},
 *       and other Java 8 date/time types serialise to ISO-8601 strings.</li>
 *   <li>Disables {@link SerializationFeature#WRITE_DATES_AS_TIMESTAMPS} so timestamps
 *       appear as {@code "2025-01-01T00:00:00Z"} rather than epoch milliseconds.</li>
 * </ul>
 */
@Configuration
public class JacksonConfig {

    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }
}
