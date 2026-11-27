package com.ramiaka.grooming;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Smoke test against local {@code ramiaka_db} (ADR 0001). Requires Postgres and credentials
 * from {@code .env} / environment variables — no Testcontainers.
 */
@SpringBootTest
@ActiveProfiles("test")
class RamiakaGroomingApplicationTests {

    @Test
    void contextLoads() {}
}
