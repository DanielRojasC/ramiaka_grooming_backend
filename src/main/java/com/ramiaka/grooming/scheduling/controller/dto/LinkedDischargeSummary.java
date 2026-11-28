package com.ramiaka.grooming.scheduling.controller.dto;

import java.time.Instant;

public record LinkedDischargeSummary(Long id, String status, String statusName, Instant deliveredAt) {}
