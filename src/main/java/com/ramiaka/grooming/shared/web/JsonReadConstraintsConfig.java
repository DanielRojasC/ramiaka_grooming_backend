package com.ramiaka.grooming.shared.web;

import org.springframework.boot.jackson.autoconfigure.JsonFactoryBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import tools.jackson.core.StreamReadConstraints;

/**
 * Caps each JSON string at 400000 characters. Runs after Boot's factory customizer, which replaces read constraints
 * with defaults.
 */
@Configuration
class JsonReadConstraintsConfig {

    static final int MAX_STRING_LENGTH = 400000;

    @Bean
    @Order(Ordered.LOWEST_PRECEDENCE)
    JsonFactoryBuilderCustomizer jsonStringLengthLimit() {
        return factory -> factory.streamReadConstraints(StreamReadConstraints.builder()
                .maxStringLength(MAX_STRING_LENGTH)
                .build());
    }
}
