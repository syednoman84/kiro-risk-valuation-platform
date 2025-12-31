package com.riskvaluation.positionservice.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

/**
 * General bean configuration for the Position Management Service.
 * 
 * Provides common beans used throughout the application.
 */
@Configuration
@ComponentScan(basePackages = {
    "com.riskvaluation.positionservice",
    "com.riskvaluation.interservice"
})
public class BeanConfiguration {

    /**
     * Creates an ObjectMapper bean for JSON serialization/deserialization.
     * Includes support for Java 8 date/time types (LocalDateTime, etc).
     * 
     * @return ObjectMapper instance
     */
    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }

    /**
     * Creates a RestTemplate bean for HTTP communication.
     * 
     * @param builder RestTemplateBuilder
     * @return RestTemplate instance
     */
    @Bean
    public RestTemplate restTemplate(RestTemplateBuilder builder) {
        return builder.build();
    }
}
