package com.ramiaka.grooming.client.model.client;

import com.ramiaka.grooming.catalog.model.documenttype.DocumentType;
import com.ramiaka.grooming.shared.persistence.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

@Entity
@Table(schema = "business", name = "client")
public class Client extends BaseEntity {

    private static final String DEFAULT_CITY = "Bogotá";

    @Column(name = "first_name", nullable = false, length = 80)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 80)
    private String lastName;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "document_type_id", nullable = false)
    private @Nullable DocumentType documentType;

    @Column(name = "document_number", nullable = false, length = 30)
    private String documentNumber;

    @Column(name = "primary_phone", nullable = false, length = 20)
    private String primaryPhone;

    @Column(name = "secondary_phone", length = 20)
    private @Nullable String secondaryPhone;

    @Column(length = 255)
    private @Nullable String email;

    @Column(nullable = false, length = 200)
    private String address;

    @Column(length = 100)
    private @Nullable String neighborhood;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(columnDefinition = "text")
    private @Nullable String notes;

    @Column(nullable = false)
    private boolean active;

    protected Client() {
        this.firstName = "";
        this.lastName = "";
        this.documentType = null;
        this.documentNumber = "";
        this.primaryPhone = "";
        this.address = "";
        this.city = DEFAULT_CITY;
        this.active = true;
    }

    private Client(
            String firstName,
            String lastName,
            DocumentType documentType,
            String documentNumber,
            String primaryPhone,
            @Nullable String secondaryPhone,
            @Nullable String email,
            String address,
            @Nullable String neighborhood,
            @Nullable String city,
            @Nullable String notes) {
        this.firstName = requireStrip(firstName, "firstName", 80);
        this.lastName = requireStrip(lastName, "lastName", 80);
        this.documentType = Objects.requireNonNull(documentType, "documentType");
        this.documentNumber = requireStrip(documentNumber, "documentNumber", 30);
        this.primaryPhone = normalizePhone(primaryPhone);
        this.secondaryPhone = normalizeOptionalPhone(secondaryPhone);
        this.email = normalizeEmail(email);
        this.address = requireStrip(address, "address", 200);
        this.neighborhood = blankToNull(neighborhood, 100);
        this.city = resolveCity(city);
        this.notes = blankToNull(notes, Integer.MAX_VALUE);
        this.active = true;
    }

    public static Client register(
            String firstName,
            String lastName,
            DocumentType documentType,
            String documentNumber,
            String primaryPhone,
            @Nullable String secondaryPhone,
            @Nullable String email,
            String address,
            @Nullable String neighborhood,
            @Nullable String city,
            @Nullable String notes) {
        return new Client(
                firstName,
                lastName,
                documentType,
                documentNumber,
                primaryPhone,
                secondaryPhone,
                email,
                address,
                neighborhood,
                city,
                notes);
    }

    /**
     * Replaces every editable field (optional {@code null}/blank values clear the stored one), normalizing like the
     * registration. {@code active} is untouched.
     *
     * @return the names of the fields whose value actually changed (empty when nothing changed)
     */
    public Set<String> update(
            DocumentType documentType,
            String firstName,
            String lastName,
            String documentNumber,
            String primaryPhone,
            @Nullable String secondaryPhone,
            @Nullable String email,
            String address,
            @Nullable String neighborhood,
            @Nullable String city,
            @Nullable String notes) {
        Objects.requireNonNull(documentType, "documentType");
        var newFirstName = requireStrip(firstName, "firstName", 80);
        var newLastName = requireStrip(lastName, "lastName", 80);
        var newDocumentNumber = requireStrip(documentNumber, "documentNumber", 30);
        var newPrimaryPhone = normalizePhone(primaryPhone);
        var newSecondaryPhone = normalizeOptionalPhone(secondaryPhone);
        var newEmail = normalizeEmail(email);
        var newAddress = requireStrip(address, "address", 200);
        var newNeighborhood = blankToNull(neighborhood, 100);
        var newCity = resolveCity(city);
        var newNotes = blankToNull(notes, Integer.MAX_VALUE);

        var changed = new LinkedHashSet<String>();
        if (!this.firstName.equals(newFirstName)) {
            changed.add("firstName");
        }
        if (!this.lastName.equals(newLastName)) {
            changed.add("lastName");
        }
        if (!getDocumentTypeId().equals(documentType.getId())) {
            changed.add("documentTypeId");
        }
        if (!this.documentNumber.equals(newDocumentNumber)) {
            changed.add("documentNumber");
        }
        if (!this.primaryPhone.equals(newPrimaryPhone)) {
            changed.add("primaryPhone");
        }
        if (!Objects.equals(this.secondaryPhone, newSecondaryPhone)) {
            changed.add("secondaryPhone");
        }
        if (!Objects.equals(this.email, newEmail)) {
            changed.add("email");
        }
        if (!this.address.equals(newAddress)) {
            changed.add("address");
        }
        if (!Objects.equals(this.neighborhood, newNeighborhood)) {
            changed.add("neighborhood");
        }
        if (!this.city.equals(newCity)) {
            changed.add("city");
        }
        if (!Objects.equals(this.notes, newNotes)) {
            changed.add("notes");
        }
        if (changed.isEmpty()) {
            return changed;
        }

        this.firstName = newFirstName;
        this.lastName = newLastName;
        if (changed.contains("documentTypeId")) {
            this.documentType = documentType;
        }
        this.documentNumber = newDocumentNumber;
        this.primaryPhone = newPrimaryPhone;
        this.secondaryPhone = newSecondaryPhone;
        this.email = newEmail;
        this.address = newAddress;
        this.neighborhood = newNeighborhood;
        this.city = newCity;
        this.notes = newNotes;
        return changed;
    }

    /** @return {@code true} when the state changed (it was active) */
    public boolean deactivate() {
        if (!active) {
            return false;
        }
        active = false;
        return true;
    }

    /** @return {@code true} when the state changed (it was inactive) */
    public boolean reactivate() {
        if (active) {
            return false;
        }
        active = true;
        return true;
    }

    public static String normalizePhone(String phone) {
        return Objects.requireNonNull(phone, "phone").replace(" ", "").strip();
    }

    public String fullName() {
        return firstName + " " + lastName;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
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

    public String getPrimaryPhone() {
        return primaryPhone;
    }

    public @Nullable String getSecondaryPhone() {
        return secondaryPhone;
    }

    public @Nullable String getEmail() {
        return email;
    }

    public String getAddress() {
        return address;
    }

    public @Nullable String getNeighborhood() {
        return neighborhood;
    }

    public String getCity() {
        return city;
    }

    public @Nullable String getNotes() {
        return notes;
    }

    public boolean isActive() {
        return active;
    }

    private static String requireStrip(String value, String field, int max) {
        var stripped = Objects.requireNonNull(value, field).strip();
        if (stripped.isEmpty() || stripped.length() > max) {
            throw new IllegalArgumentException(field + " must be 1.." + max + " characters");
        }
        return stripped;
    }

    private static @Nullable String blankToNull(@Nullable String value, int max) {
        if (value == null || value.isBlank()) {
            return null;
        }
        var stripped = value.strip();
        if (stripped.length() > max) {
            throw new IllegalArgumentException("value must be at most " + max + " characters");
        }
        return stripped;
    }

    private static @Nullable String normalizeOptionalPhone(@Nullable String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        return normalizePhone(phone);
    }

    private static @Nullable String normalizeEmail(@Nullable String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private static String resolveCity(@Nullable String city) {
        if (city == null || city.isBlank()) {
            return DEFAULT_CITY;
        }
        return requireStrip(city, "city", 100);
    }
}
