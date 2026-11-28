package com.ramiaka.grooming.discharge.controller.dto;

import jakarta.validation.constraints.NotNull;

public record CreateDischargeRequest(@NotNull Long groomingSessionId) {}
