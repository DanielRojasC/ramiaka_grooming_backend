package com.ramiaka.grooming.auth.service.support;

import com.ramiaka.grooming.auth.exception.enums.AuthError;
import com.ramiaka.grooming.shared.error.exception.BusinessRuleException;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class PasswordPolicy {

    private final Set<String> commonPasswords;

    public PasswordPolicy() {
        this.commonPasswords = loadCommonPasswords();
    }

    public void validate(String password, String email) {
        if (password.length() < 12 || password.length() > 128) {
            throw new BusinessRuleException(AuthError.WEAK_PASSWORD);
        }
        var normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (password.equalsIgnoreCase(normalizedEmail)
                || password.equalsIgnoreCase(normalizedEmail.split("@")[0])) {
            throw new BusinessRuleException(AuthError.WEAK_PASSWORD);
        }
        if (commonPasswords.contains(password.toLowerCase(Locale.ROOT))) {
            throw new BusinessRuleException(AuthError.WEAK_PASSWORD);
        }
    }

    private static Set<String> loadCommonPasswords() {
        try (var reader = new BufferedReader(new InputStreamReader(
                new ClassPathResource("security/common-passwords.txt").getInputStream(), StandardCharsets.UTF_8))) {
            return reader.lines()
                    .map(String::trim)
                    .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                    .map(line -> line.toLowerCase(Locale.ROOT))
                    .collect(Collectors.toUnmodifiableSet());
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to load common-passwords.txt", exception);
        }
    }
}
