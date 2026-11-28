package com.ramiaka.grooming.scheduling.controller.dto;

import java.time.Instant;

public record LinkedAdmissionSummary(Long id, String status, String statusName, Instant receivedAt) {}
