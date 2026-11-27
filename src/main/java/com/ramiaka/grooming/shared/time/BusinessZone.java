package com.ramiaka.grooming.shared.time;

import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("ramiaka.business")
public record BusinessZone(ZoneId zone) {

    public BusinessZone {
        if (zone == null) {
            zone = ZoneId.of("America/Bogota");
        }
    }
}
