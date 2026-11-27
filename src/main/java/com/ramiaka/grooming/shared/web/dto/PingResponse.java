package com.ramiaka.grooming.shared.web.dto;

public record PingResponse(String status) {

    public static PingResponse ok() {
        return new PingResponse("ok");
    }
}
