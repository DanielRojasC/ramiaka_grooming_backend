package com.ramiaka.grooming.pet.model.pet;

import com.ramiaka.grooming.catalog.model.breed.Breed;
import com.ramiaka.grooming.catalog.model.species.Species;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import org.hibernate.annotations.Formula;
import org.hibernate.annotations.Immutable;
import org.jspecify.annotations.Nullable;

/**
 * Read-only listing view of {@code business.pet} (ADR 0022): only the summary columns, never the
 * {@code profile_photo_url} text, whose version is computed by PostgreSQL. Attribute names match {@link Pet} so the
 * same filters and sort whitelist apply.
 */
@Entity
@Immutable
@Table(schema = "business", name = "pet")
public class PetListing {

    @Id
    private @Nullable Long id;

    @Column(name = "client_id", nullable = false, insertable = false, updatable = false)
    private @Nullable Long clientId;

    @Column(nullable = false, length = 80, insertable = false, updatable = false)
    private @Nullable String name;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "specie_id", nullable = false, insertable = false, updatable = false)
    private @Nullable Species species;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "breed_id", insertable = false, updatable = false)
    private @Nullable Breed breed;

    @Column(name = "has_bitten_before", nullable = false, insertable = false, updatable = false)
    private boolean hasBittenBefore;

    @Column(name = "requires_muzzle", nullable = false, insertable = false, updatable = false)
    private boolean requiresMuzzle;

    @Column(nullable = false, insertable = false, updatable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private @Nullable Instant createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private @Nullable Instant updatedAt;

    @Formula(PetProfilePhoto.VERSION_SQL)
    private @Nullable String profilePhotoVersion;

    protected PetListing() {}

    public Long getId() {
        return Objects.requireNonNull(id, "id");
    }

    public Long getClientId() {
        return Objects.requireNonNull(clientId, "clientId");
    }

    public String getName() {
        return Objects.requireNonNull(name, "name");
    }

    public Species getSpecies() {
        return Objects.requireNonNull(species, "species");
    }

    public Long getSpecieId() {
        return getSpecies().getId();
    }

    public @Nullable Breed getBreed() {
        return breed;
    }

    public @Nullable Long getBreedId() {
        return breed == null ? null : breed.getId();
    }

    public boolean isHasBittenBefore() {
        return hasBittenBefore;
    }

    public boolean isRequiresMuzzle() {
        return requiresMuzzle;
    }

    public boolean isActive() {
        return active;
    }

    public @Nullable String getProfilePhotoVersion() {
        return profilePhotoVersion;
    }

    /** Same opaque token as {@code Pet#versionToken()} (ADR 0004). */
    public String versionToken() {
        return Objects.requireNonNull(updatedAt, "updatedAt")
                .truncatedTo(ChronoUnit.MICROS)
                .toString();
    }

    @Override
    public final boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof PetListing that)) {
            return false;
        }
        return id != null && id.equals(that.id);
    }

    @Override
    public final int hashCode() {
        return PetListing.class.hashCode();
    }
}
