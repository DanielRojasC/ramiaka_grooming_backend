package com.ramiaka.grooming.pet.model.pet;

import com.ramiaka.grooming.catalog.model.ageunit.AgeUnit;
import com.ramiaka.grooming.catalog.model.breed.Breed;
import com.ramiaka.grooming.catalog.model.coattype.CoatType;
import com.ramiaka.grooming.catalog.model.petsize.PetSize;
import com.ramiaka.grooming.catalog.model.sex.Sex;
import com.ramiaka.grooming.catalog.model.species.Species;
import com.ramiaka.grooming.shared.persistence.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

@Entity
@Table(schema = "business", name = "pet")
public class Pet extends BaseEntity {

    @Column(name = "client_id", nullable = false, updatable = false)
    private Long clientId;

    @Column(nullable = false, length = 80)
    private String name;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "specie_id", nullable = false)
    private @Nullable Species species;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "breed_id")
    private @Nullable Breed breed;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sex_id")
    private @Nullable Sex sex;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "size_id")
    private @Nullable PetSize size;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "coat_type_id")
    private @Nullable CoatType coatType;

    @Column(name = "birth_date")
    private @Nullable LocalDate birthDate;

    @Column(name = "age_value", precision = 5, scale = 1)
    private @Nullable BigDecimal ageValue;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "age_unit_id")
    private @Nullable AgeUnit ageUnit;

    @Column(name = "weight_kg", precision = 5, scale = 2)
    private @Nullable BigDecimal weightKg;

    @Column(length = 80)
    private @Nullable String color;

    @Column(columnDefinition = "text")
    private @Nullable String notes;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "vaccination_complete", nullable = false)
    private boolean vaccinationComplete;

    @Column(name = "deworming_complete", nullable = false)
    private boolean dewormingComplete;

    @Column(name = "profile_photo_url", columnDefinition = "text")
    private @Nullable String profilePhotoUrl;

    @Column
    private @Nullable Boolean sterilized;

    @Column(columnDefinition = "text")
    private @Nullable String allergies;

    @Column(name = "preexisting_conditions", columnDefinition = "text")
    private @Nullable String preexistingConditions;

    @Column(name = "has_bitten_before", nullable = false)
    private boolean hasBittenBefore;

    @Column(name = "requires_muzzle", nullable = false)
    private boolean requiresMuzzle;

    protected Pet() {
        this.clientId = 0L;
        this.name = "";
        this.species = null;
        this.active = true;
        this.vaccinationComplete = false;
        this.dewormingComplete = false;
        this.hasBittenBefore = false;
        this.requiresMuzzle = false;
    }

    private Pet(
            Long clientId,
            String name,
            Species species,
            @Nullable Breed breed,
            @Nullable Sex sex,
            @Nullable PetSize size,
            @Nullable CoatType coatType,
            @Nullable LocalDate birthDate,
            @Nullable BigDecimal ageValue,
            @Nullable AgeUnit ageUnit,
            @Nullable BigDecimal weightKg,
            @Nullable String color,
            boolean vaccinationComplete,
            boolean dewormingComplete,
            boolean hasBittenBefore,
            boolean requiresMuzzle,
            @Nullable Boolean sterilized,
            @Nullable String allergies,
            @Nullable String preexistingConditions,
            @Nullable String notes) {
        this.clientId = Objects.requireNonNull(clientId, "clientId");
        this.name = requireName(name);
        this.species = Objects.requireNonNull(species, "species");
        this.breed = breed;
        this.sex = sex;
        this.size = size;
        this.coatType = coatType;
        this.birthDate = birthDate;
        requireAgePair(ageValue, ageUnit);
        this.ageValue = ageValue;
        this.ageUnit = ageUnit;
        this.weightKg = weightKg;
        this.color = blankToNull(color, 80);
        this.vaccinationComplete = vaccinationComplete;
        this.dewormingComplete = dewormingComplete;
        this.hasBittenBefore = hasBittenBefore;
        this.requiresMuzzle = requiresMuzzle;
        this.sterilized = sterilized;
        this.allergies = blankToNull(allergies, Integer.MAX_VALUE);
        this.preexistingConditions = blankToNull(preexistingConditions, Integer.MAX_VALUE);
        this.notes = blankToNull(notes, Integer.MAX_VALUE);
        this.active = true;
    }

    public static Pet registerForClient(
            Long clientId,
            String name,
            Species species,
            @Nullable Breed breed,
            @Nullable Sex sex,
            @Nullable PetSize size,
            @Nullable CoatType coatType,
            @Nullable LocalDate birthDate,
            @Nullable BigDecimal ageValue,
            @Nullable AgeUnit ageUnit,
            @Nullable BigDecimal weightKg,
            @Nullable String color,
            boolean vaccinationComplete,
            boolean dewormingComplete,
            boolean hasBittenBefore,
            boolean requiresMuzzle,
            @Nullable Boolean sterilized,
            @Nullable String allergies,
            @Nullable String preexistingConditions,
            @Nullable String notes) {
        return new Pet(
                clientId,
                name,
                species,
                breed,
                sex,
                size,
                coatType,
                birthDate,
                ageValue,
                ageUnit,
                weightKg,
                color,
                vaccinationComplete,
                dewormingComplete,
                hasBittenBefore,
                requiresMuzzle,
                sterilized,
                allergies,
                preexistingConditions,
                notes);
    }

    /**
     * Replaces every editable field (optional {@code null}/blank values clear the stored one). {@code clientId} and
     * {@code active} are untouched. Fields outside the edit contract (birthDate, weight, allergies, …) are preserved.
     *
     * @return the names of the fields whose value actually changed (empty when nothing changed)
     */
    public Set<String> update(
            String name,
            Species species,
            @Nullable Breed breed,
            @Nullable Sex sex,
            @Nullable PetSize size,
            @Nullable CoatType coatType,
            @Nullable String color,
            @Nullable String notes,
            boolean vaccinationComplete,
            boolean dewormingComplete,
            boolean hasBittenBefore,
            boolean requiresMuzzle,
            @Nullable Boolean sterilized) {
        Objects.requireNonNull(species, "species");
        var newName = requireName(name);
        var newColor = blankToNull(color, 80);
        var newNotes = blankToNull(notes, Integer.MAX_VALUE);

        var changed = new LinkedHashSet<String>();
        if (!this.name.equals(newName)) {
            changed.add("name");
        }
        if (!getSpecieId().equals(species.getId())) {
            changed.add("specieId");
        }
        if (!Objects.equals(getBreedId(), breed == null ? null : breed.getId())) {
            changed.add("breedId");
        }
        if (!Objects.equals(getSexId(), sex == null ? null : sex.getId())) {
            changed.add("sexId");
        }
        if (!Objects.equals(getSizeId(), size == null ? null : size.getId())) {
            changed.add("sizeId");
        }
        if (!Objects.equals(getCoatTypeId(), coatType == null ? null : coatType.getId())) {
            changed.add("coatTypeId");
        }
        if (!Objects.equals(this.color, newColor)) {
            changed.add("color");
        }
        if (!Objects.equals(this.notes, newNotes)) {
            changed.add("notes");
        }
        if (this.vaccinationComplete != vaccinationComplete) {
            changed.add("vaccinationComplete");
        }
        if (this.dewormingComplete != dewormingComplete) {
            changed.add("dewormingComplete");
        }
        if (this.hasBittenBefore != hasBittenBefore) {
            changed.add("hasBittenBefore");
        }
        if (this.requiresMuzzle != requiresMuzzle) {
            changed.add("requiresMuzzle");
        }
        if (!Objects.equals(this.sterilized, sterilized)) {
            changed.add("sterilized");
        }
        if (changed.isEmpty()) {
            return changed;
        }

        this.name = newName;
        if (changed.contains("specieId")) {
            this.species = species;
        }
        this.breed = breed;
        this.sex = sex;
        this.size = size;
        this.coatType = coatType;
        this.color = newColor;
        this.notes = newNotes;
        this.vaccinationComplete = vaccinationComplete;
        this.dewormingComplete = dewormingComplete;
        this.hasBittenBefore = hasBittenBefore;
        this.requiresMuzzle = requiresMuzzle;
        this.sterilized = sterilized;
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

    public Long getClientId() {
        return clientId;
    }

    public String getName() {
        return name;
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

    public @Nullable Sex getSex() {
        return sex;
    }

    public @Nullable Long getSexId() {
        return sex == null ? null : sex.getId();
    }

    public @Nullable PetSize getSize() {
        return size;
    }

    public @Nullable Long getSizeId() {
        return size == null ? null : size.getId();
    }

    public @Nullable CoatType getCoatType() {
        return coatType;
    }

    public @Nullable Long getCoatTypeId() {
        return coatType == null ? null : coatType.getId();
    }

    public @Nullable LocalDate getBirthDate() {
        return birthDate;
    }

    public @Nullable BigDecimal getAgeValue() {
        return ageValue;
    }

    public @Nullable AgeUnit getAgeUnit() {
        return ageUnit;
    }

    public @Nullable BigDecimal getWeightKg() {
        return weightKg;
    }

    public @Nullable String getColor() {
        return color;
    }

    public @Nullable String getNotes() {
        return notes;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isVaccinationComplete() {
        return vaccinationComplete;
    }

    public boolean isDewormingComplete() {
        return dewormingComplete;
    }

    public boolean isHasBittenBefore() {
        return hasBittenBefore;
    }

    public boolean isRequiresMuzzle() {
        return requiresMuzzle;
    }

    public @Nullable Boolean getSterilized() {
        return sterilized;
    }

    public @Nullable String getAllergies() {
        return allergies;
    }

    public @Nullable String getPreexistingConditions() {
        return preexistingConditions;
    }

    private static String requireName(String name) {
        var stripped = Objects.requireNonNull(name, "name").strip();
        if (stripped.isEmpty() || stripped.length() > 80) {
            throw new IllegalArgumentException("name must be 1..80 characters");
        }
        return stripped;
    }

    private static void requireAgePair(@Nullable BigDecimal ageValue, @Nullable AgeUnit ageUnit) {
        var hasValue = ageValue != null;
        var hasUnit = ageUnit != null;
        if (hasValue != hasUnit) {
            throw new IllegalArgumentException("ageValue and ageUnitId must both be set or both be null");
        }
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
}
