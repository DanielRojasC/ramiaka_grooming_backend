package com.ramiaka.grooming.auth.service.bootstrap;

import com.ramiaka.grooming.auth.model.user.User;
import com.ramiaka.grooming.auth.repository.user.UserRepository;
import com.ramiaka.grooming.auth.service.support.PasswordPolicy;
import com.ramiaka.grooming.catalog.repository.documenttype.DocumentTypeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile({"local", "test"})
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final UserRepository users;
    private final DocumentTypeRepository documentTypes;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;
    private final Environment environment;

    public AdminBootstrapRunner(
            UserRepository users,
            DocumentTypeRepository documentTypes,
            PasswordEncoder passwordEncoder,
            PasswordPolicy passwordPolicy,
            Environment environment) {
        this.users = users;
        this.documentTypes = documentTypes;
        this.passwordEncoder = passwordEncoder;
        this.passwordPolicy = passwordPolicy;
        this.environment = environment;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0) {
            return;
        }
        var email = environment.getProperty("RAMIAKA_BOOTSTRAP_ADMIN_EMAIL");
        var password = environment.getProperty("RAMIAKA_BOOTSTRAP_ADMIN_PASSWORD");
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            log.warn("No users present and bootstrap admin env vars are missing; API login unavailable until created.");
            return;
        }
        var name = environment.getProperty("RAMIAKA_BOOTSTRAP_ADMIN_NAME", "Administrador");
        var documentTypeId = Long.parseLong(environment.getProperty("RAMIAKA_BOOTSTRAP_ADMIN_DOCUMENT_TYPE_ID", "1"));
        var documentNumber = environment.getProperty("RAMIAKA_BOOTSTRAP_ADMIN_DOCUMENT_NUMBER", "1000000000");
        var documentType = documentTypes
                .findById(documentTypeId)
                .orElseThrow(() -> new IllegalStateException(
                        "Bootstrap document type id=" + documentTypeId + " not found in config.document_type"));
        passwordPolicy.validate(password, email);
        users.save(User.create(name, email, passwordEncoder.encode(password), documentType, documentNumber));
        log.info("Bootstrap ADMIN user created");
    }
}
