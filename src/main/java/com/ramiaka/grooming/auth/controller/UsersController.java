package com.ramiaka.grooming.auth.controller;

import com.ramiaka.grooming.auth.controller.dto.user.CurrentUserResponse;
import com.ramiaka.grooming.auth.service.AuthService;
import com.ramiaka.grooming.shared.web.ApiPaths;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Users", description = "Usuario autenticado")
public class UsersController {

    private final AuthService auth;

    public UsersController(AuthService auth) {
        this.auth = auth;
    }

    @GetMapping(ApiPaths.USERS_ME)
    @Operation(summary = "Devuelve el usuario de la sesión actual")
    public CurrentUserResponse me() {
        return auth.me();
    }
}
