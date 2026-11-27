package com.ramiaka.grooming.shared.persistence.config;

import org.springframework.context.annotation.Configuration;

/**
 * Persistence wiring. Legacy tables use identity + {@code created_at}/{@code updated_at} via
 * entity lifecycle callbacks (ADR 0004); no {@code AuditorAware} / by-user auditing.
 */
@Configuration
class JpaConfig {}
