package com.ramiaka.grooming.auth.model.user;

import com.ramiaka.grooming.catalog.model.documenttype.DocumentType;
import com.ramiaka.grooming.shared.persistence.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.Locale;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

@Entity
@Table(schema = "users", name = "user")
public class User extends BaseEntity {

    @Column(nullable = false, length = 100)
    private String name;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "document_type_id", nullable = false)
    private @Nullable DocumentType documentType;

    @Column(name = "document_number", nullable = false, length = 30)
    private String documentNumber;

    @Column(name = "password_hash", nullable = false, columnDefinition = "text")
    private String passwordHash;

    @Column(nullable = false, length = 255, unique = true)
    private String email;

    @Column(nullable = false)
    private boolean active;

    protected User() {
        this.name = "";
        this.documentType = null;
        this.documentNumber = "";
        this.passwordHash = "";
        this.email = "";
        this.active = true;
    }

    private User(String name, String email, String passwordHash, DocumentType documentType, String documentNumber) {
        this.name = Objects.requireNonNull(name, "name").strip();
        if (this.name.isEmpty() || this.name.length() > 100) {
            throw new IllegalArgumentException("name must be 1..100 characters");
        }
        this.email = normalizeEmail(email);
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash");
        this.documentType = Objects.requireNonNull(documentType, "documentType");
        this.documentNumber =
                Objects.requireNonNull(documentNumber, "documentNumber").strip();
        if (this.documentNumber.isEmpty() || this.documentNumber.length() > 30) {
            throw new IllegalArgumentException("documentNumber must be 1..30 characters");
        }
        this.active = true;
    }

    public static User create(
            String name, String email, String passwordHash, DocumentType documentType, String documentNumber) {
        return new User(name, email, passwordHash, documentType, documentNumber);
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public void changePassword(String newPasswordHash) {
        this.passwordHash = Objects.requireNonNull(newPasswordHash, "passwordHash");
    }

    public void deactivate() {
        this.active = false;
    }

    public void activate() {
        this.active = true;
    }

    public String getName() {
        return name;
    }

    public DocumentType getDocumentType() {
        return Objects.requireNonNull(documentType, "documentType");
    }

    public Long getDocumentTypeId() {
        return getDocumentType().getId();
    }

    public String getDocumentNumber() {
        return documentNumber;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getEmail() {
        return email;
    }

    public boolean isActive() {
        return active;
    }

    /** Display name for API responses (maps to legacy {@code name}). */
    public String getDisplayName() {
        return name;
    }
}
