package com.ramiaka.grooming.pet.controller;

import com.ramiaka.grooming.pet.controller.dto.ProfilePhotoSize;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

/**
 * Binds the lowercase {@code size} values of the contract. A failure surfaces as a type mismatch, so it answers
 * {@code 400 VALIDATION_FAILED} with {@code field = "size"} like any other unconvertible parameter.
 */
@Component
class ProfilePhotoSizeConverter implements Converter<String, ProfilePhotoSize> {

    @Override
    public ProfilePhotoSize convert(String source) {
        return ProfilePhotoSize.fromValue(source);
    }
}
