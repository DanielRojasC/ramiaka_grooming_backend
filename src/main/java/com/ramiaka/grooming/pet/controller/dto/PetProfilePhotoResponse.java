package com.ramiaka.grooming.pet.controller.dto;

/**
 * Binary profile photo of a pet (ADR 0022): decoded bytes, their media type ({@code image/jpeg} or {@code image/png})
 * and the {@code profilePhotoVersion} used as the strong ETag.
 */
public record PetProfilePhotoResponse(byte[] content, String mediaType, String version) {}
