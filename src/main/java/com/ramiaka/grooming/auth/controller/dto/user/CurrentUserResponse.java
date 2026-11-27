package com.ramiaka.grooming.auth.controller.dto.user;

import com.ramiaka.grooming.auth.model.user.User;
import com.ramiaka.grooming.auth.model.user.enums.Role;
import org.jspecify.annotations.Nullable;

public record CurrentUserResponse(
        Long id, String email, Role role, @Nullable String displayName) {

    public static CurrentUserResponse from(User user, Role role) {
        return new CurrentUserResponse(user.getId(), user.getEmail(), role, user.getDisplayName());
    }
}
