package com.ramiaka.grooming.shared.web.controller;

import com.ramiaka.grooming.shared.web.ApiPaths;
import com.ramiaka.grooming.shared.web.dto.PingResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Sistema", description = "Comprobaciones de disponibilidad de la API")
public class SystemController {

    @GetMapping(ApiPaths.SYSTEM_PING)
    @Operation(summary = "Comprobación de vida de la API")
    public PingResponse ping() {
        return PingResponse.ok();
    }
}
