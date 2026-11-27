package com.ramiaka.grooming.shared.error;

import org.jspecify.annotations.Nullable;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.validation.FieldError;

public record FieldErrorResponse(String field, String code, String message) {

    public static FieldErrorResponse from(FieldError fieldError) {
        return from(fieldError.getField(), fieldError);
    }

    public static FieldErrorResponse from(String field, MessageSourceResolvable error) {
        return new FieldErrorResponse(field, mapCode(error.getCodes()), resolveMessage(error.getDefaultMessage()));
    }

    // Bean Validation codes run from the most specific ("Size.request.name") to the bare constraint name ("Size").
    private static String mapCode(String @Nullable [] codes) {
        if (codes == null || codes.length == 0) {
            return "INVALID";
        }
        var annotationCode = codes[codes.length - 1];
        return switch (annotationCode == null ? "" : annotationCode) {
            case "NotNull", "NotBlank", "NotEmpty" -> "REQUIRED";
            case "Size", "Length", "Min", "Max", "DecimalMin", "DecimalMax" -> "INVALID_LENGTH";
            case "Email", "Pattern", "Digits" -> "INVALID_FORMAT";
            default -> "INVALID";
        };
    }

    private static String resolveMessage(@Nullable String defaultMessage) {
        return defaultMessage == null || defaultMessage.isBlank() ? "Valor inválido." : defaultMessage;
    }
}
