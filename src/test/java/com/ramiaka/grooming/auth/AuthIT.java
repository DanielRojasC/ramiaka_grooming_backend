package com.ramiaka.grooming.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.ramiaka.grooming.auth.model.user.User;
import com.ramiaka.grooming.auth.repository.user.UserRepository;
import com.ramiaka.grooming.auth.service.support.AccessTokenIssuer;
import com.ramiaka.grooming.auth.service.support.PasswordResetRegistry;
import com.ramiaka.grooming.catalog.repository.documenttype.DocumentTypeRepository;
import com.ramiaka.grooming.shared.web.ApiPaths;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIT {

    private static final long DOCUMENT_TYPE_CC = 1L;

    @Autowired
    MockMvc mockMvc;

    @Autowired
    UserRepository users;

    @Autowired
    DocumentTypeRepository documentTypes;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    AccessTokenIssuer tokenIssuer;

    @Autowired
    PasswordResetRegistry passwordResetRegistry;

    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanup() {
        for (var id : createdUserIds) {
            users.deleteById(id);
        }
        createdUserIds.clear();
    }

    @Test
    void loginMeRefreshReuseLockoutLogoutAndChangePassword() throws Exception {
        var email = "it-" + UUID.randomUUID() + "@ramiaka.local";
        var password = "RamiakaTestPass123!";
        createUser("IT User", email, password);

        var login = login(email, password);
        var accessToken = read(login, "$.accessToken");
        var refreshToken = read(login, "$.refreshToken");

        mockMvc.perform(get(ApiPaths.USERS_ME).header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.displayName").value("IT User"));

        var refreshed = mockMvc.perform(post(ApiPaths.AUTH + "/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();
        var newRefresh = read(refreshed, "$.refreshToken");
        assertThat(newRefresh).isNotEqualTo(refreshToken);

        mockMvc.perform(post(ApiPaths.AUTH + "/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("SESSION_REVOKED"));

        mockMvc.perform(post(ApiPaths.AUTH + "/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + newRefresh + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("SESSION_REVOKED"));

        var lockEmail = "lock-" + UUID.randomUUID() + "@ramiaka.local";
        createUser("Lock User", lockEmail, password);
        for (var i = 0; i < 5; i++) {
            mockMvc.perform(post(ApiPaths.AUTH + "/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"" + lockEmail + "\",\"password\":\"wrong-password-xx\"}"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        }
        mockMvc.perform(post(ApiPaths.AUTH + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + lockEmail + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"));

        var sessionEmail = "session-" + UUID.randomUUID() + "@ramiaka.local";
        createUser("Session User", sessionEmail, password);
        var sessionLogin = login(sessionEmail, password);
        var sessionRefresh = read(sessionLogin, "$.refreshToken");
        var sessionAccess = read(sessionLogin, "$.accessToken");

        mockMvc.perform(post(ApiPaths.AUTH + "/logout")
                        .header("Authorization", "Bearer " + sessionAccess)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + sessionRefresh + "\"}"))
                .andExpect(status().isNoContent());

        mockMvc.perform(post(ApiPaths.AUTH + "/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + sessionRefresh + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("SESSION_REVOKED"));

        var changeEmail = "change-" + UUID.randomUUID() + "@ramiaka.local";
        createUser("Change User", changeEmail, password);
        var changeLogin = login(changeEmail, password);
        var changeAccess = read(changeLogin, "$.accessToken");
        var changeRefresh = read(changeLogin, "$.refreshToken");
        var newPassword = "RamiakaChanged456!";

        mockMvc.perform(post(ApiPaths.AUTH + "/password/change")
                        .header("Authorization", "Bearer " + changeAccess)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"" + password + "\",\"newPassword\":\"" + newPassword + "\"}"))
                .andExpect(status().isNoContent());

        mockMvc.perform(post(ApiPaths.AUTH + "/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + changeRefresh + "\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post(ApiPaths.AUTH + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + changeEmail + "\",\"password\":\"" + newPassword + "\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void forgotPasswordAlwaysAcceptedAndResetWorks() throws Exception {
        var email = "reset-" + UUID.randomUUID() + "@ramiaka.local";
        var password = "RamiakaResetPass123!";
        var user = createUser("Reset User", email, password);

        mockMvc.perform(post(ApiPaths.AUTH + "/password/forgot")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\"}"))
                .andExpect(status().isAccepted());

        mockMvc.perform(post(ApiPaths.AUTH + "/password/forgot")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"missing-" + UUID.randomUUID() + "@ramiaka.local\"}"))
                .andExpect(status().isAccepted());

        var stale = tokenIssuer.issuePasswordReset(user);
        passwordResetRegistry.activate(user.getId(), stale.jti());

        mockMvc.perform(post(ApiPaths.AUTH + "/password/forgot")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\"}"))
                .andExpect(status().isAccepted());

        mockMvc.perform(post(ApiPaths.AUTH + "/password/reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + stale.token() + "\",\"newPassword\":\"RamiakaStaleShouldFail1!\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_RESET_TOKEN"));

        var usable = tokenIssuer.issuePasswordReset(user);
        passwordResetRegistry.activate(user.getId(), usable.jti());
        var newPassword = "RamiakaResetDone999!";

        mockMvc.perform(post(ApiPaths.AUTH + "/password/reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + usable.token() + "\",\"newPassword\":\"" + newPassword + "\"}"))
                .andExpect(status().isNoContent());

        mockMvc.perform(post(ApiPaths.AUTH + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + newPassword + "\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void bootstrapAdminCanLoginWhenPresent() throws Exception {
        if (users.findByEmail("admin@ramiaka.local").isEmpty()) {
            return;
        }
        mockMvc.perform(post(ApiPaths.AUTH + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"admin@ramiaka.local","password":"RamiakaAdmin123!"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    private User createUser(String name, String email, String password) {
        var documentType = documentTypes
                .findById(DOCUMENT_TYPE_CC)
                .orElseThrow(
                        () -> new IllegalStateException("Document type CC (id=1) missing in config.document_type"));
        var doc =
                String.valueOf(Math.abs(UUID.randomUUID().getMostSignificantBits() % 9_000_000_000L) + 1_000_000_000L);
        var saved = users.save(User.create(name, email, passwordEncoder.encode(password), documentType, doc));
        createdUserIds.add(saved.getId());
        return saved;
    }

    private MvcResult login(String email, String password) throws Exception {
        return mockMvc.perform(post(ApiPaths.AUTH + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
    }

    private static String read(MvcResult result, String path) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), path);
    }
}
