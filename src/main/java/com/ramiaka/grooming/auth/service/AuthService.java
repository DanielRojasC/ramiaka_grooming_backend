package com.ramiaka.grooming.auth.service;

import com.ramiaka.grooming.auth.controller.dto.auth.LoginRequest;
import com.ramiaka.grooming.auth.controller.dto.auth.LogoutRequest;
import com.ramiaka.grooming.auth.controller.dto.auth.RefreshRequest;
import com.ramiaka.grooming.auth.controller.dto.auth.TokenResponse;
import com.ramiaka.grooming.auth.controller.dto.password.ChangePasswordRequest;
import com.ramiaka.grooming.auth.controller.dto.password.ForgotPasswordRequest;
import com.ramiaka.grooming.auth.controller.dto.password.ResetPasswordRequest;
import com.ramiaka.grooming.auth.controller.dto.user.CurrentUserResponse;

public interface AuthService {
    TokenResponse login(LoginRequest request);

    TokenResponse refresh(RefreshRequest request);

    void logout(LogoutRequest request);

    void forgotPassword(ForgotPasswordRequest request);

    void resetPassword(ResetPasswordRequest request);

    void changePassword(ChangePasswordRequest request);

    CurrentUserResponse me();
}
