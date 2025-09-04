package com.promoquoter.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.io.IOException;
import java.math.BigDecimal;


/**
 * Jackson configuration for consistent JSON serialization.
 */
@Configuration
public class JacksonConfig {

    /**
     * Custom BigDecimal serializer to serialize as numbers with proper decimal formatting.
     */
    public static class BigDecimalSerializer extends JsonSerializer<BigDecimal> {
        @Override
        public void serialize(BigDecimal value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
            if (value == null) {
                gen.writeNull();
            } else {
                // Serialize as number to ensure consistent formatting with 2 decimal places
                BigDecimal scaledValue = value.setScale(2, java.math.RoundingMode.HALF_UP);
                // Use writeRawValue to preserve exact decimal representation
                gen.writeRawValue(scaledValue.toPlainString());
            }
        }
    }

    /**
     * Configure ObjectMapper with custom BigDecimal serialization and Java 8 time support.
     */
    @Bean
    @Primary
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        
        // Add Java 8 time support
        mapper.registerModule(new JavaTimeModule());
        
        // Add custom BigDecimal serialization
        SimpleModule module = new SimpleModule();
        module.addSerializer(BigDecimal.class, new BigDecimalSerializer());
        mapper.registerModule(module);
        
        return mapper;
    }
}