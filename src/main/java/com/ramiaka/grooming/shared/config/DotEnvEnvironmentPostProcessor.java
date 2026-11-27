package com.ramiaka.grooming.shared.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Loads a project-root {@code .env} into the Spring {@link ConfigurableEnvironment}. Replaces
 * {@code me.paulschwarz:spring-dotenv}, which is not compatible with Spring Boot 4.2
 * ({@code ConfigurableBootstrapContext} package move).
 */
@Order(Ordered.LOWEST_PRECEDENCE)
public class DotEnvEnvironmentPostProcessor implements EnvironmentPostProcessor {

    static final String PROPERTY_SOURCE_NAME = "ramiakaDotEnv";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        var envFile = Path.of(".env");
        if (!Files.isRegularFile(envFile)) {
            return;
        }
        try {
            var values = parse(envFile);
            if (values.isEmpty()) {
                return;
            }
            var propertySources = environment.getPropertySources();
            var source = new MapPropertySource(PROPERTY_SOURCE_NAME, values);
            if (propertySources.contains("systemEnvironment")) {
                propertySources.addAfter("systemEnvironment", source);
            } else {
                propertySources.addLast(source);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to read .env from " + envFile.toAbsolutePath(), exception);
        }
    }

    static Map<String, Object> parse(Path envFile) throws IOException {
        var values = new LinkedHashMap<String, Object>();
        for (String rawLine : Files.readAllLines(envFile)) {
            var line = rawLine.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (line.startsWith("export ")) {
                line = line.substring("export ".length()).trim();
            }
            var separator = line.indexOf('=');
            if (separator <= 0) {
                continue;
            }
            var key = line.substring(0, separator).trim();
            var value = stripQuotes(line.substring(separator + 1).trim());
            values.putIfAbsent(key, value);
        }
        return values;
    }

    private static String stripQuotes(String value) {
        if (value.length() >= 2) {
            var first = value.charAt(0);
            var last = value.charAt(value.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                return value.substring(1, value.length() - 1);
            }
        }
        return value;
    }
}
