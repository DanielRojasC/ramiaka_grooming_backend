package com.ramiaka.grooming.pet.model.pet;

import com.ramiaka.grooming.catalog.model.ageunit.AgeUnit;
import com.ramiaka.grooming.catalog.model.breed.Breed;
import com.ramiaka.grooming.catalog.model.coattype.CoatType;
import com.ramiaka.grooming.catalog.model.petsize.PetSize;
import com.ramiaka.grooming.catalog.model.sex.Sex;
import com.ramiaka.grooming.catalog.model.species.Species;
import com.ramiaka.grooming.pet.model.pet.enums.BathReaction;
import com.ramiaka.grooming.pet.model.pet.enums.DogSocialization;
import com.ramiaka.grooming.pet.model.pet.enums.DryerNoiseReaction;
import com.ramiaka.grooming.pet.model.pet.enums.ManipulationTolerance;
import com.ramiaka.grooming.pet.model.pet.enums.ToolsReaction;
import com.ramiaka.grooming.shared.persistence.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

    @Column(name = "current_medications", columnDefinition = "text")
    private @Nullable String currentMedications;

    @Column(name = "has_bitten_before", nullable = false)
    private boolean hasBittenBefore;

    @Column(name = "requires_muzzle", nullable = false)
    private boolean requiresMuzzle;

    @Enumerated(EnumType.STRING)
    @Column(name = "manipulation_paws", length = 20)
    private @Nullable ManipulationTolerance manipulationPaws;

    @Enumerated(EnumType.STRING)
    @Column(name = "manipulation_ears", length = 20)
    private @Nullable ManipulationTolerance manipulationEars;

    @Enumerated(EnumType.STRING)
    @Column(name = "manipulation_muzzle", length = 20)
    private @Nullable ManipulationTolerance manipulationMuzzle;

    @Enumerated(EnumType.STRING)
    @Column(name = "manipulation_tail", length = 20)
    private @Nullable ManipulationTolerance manipulationTail;

    @Enumerated(EnumType.STRING)
    @Column(name = "manipulation_belly", length = 20)
    private @Nullable ManipulationTolerance manipulationBelly;

    @Enumerated(EnumType.STRING)
    @Column(name = "manipulation_back", length = 20)
    private @Nullable ManipulationTolerance manipulationBack;

    @Column(name = "manipulation_notes", columnDefinition = "text")
    private @Nullable String manipulationNotes;

    @Enumerated(EnumType.STRING)
    @Column(name = "bath_reaction", length = 20)
    private @Nullable BathReaction bathReaction;

    @Enumerated(EnumType.STRING)
    @Column(name = "dryer_noise_reaction", length = 20)
    private @Nullable DryerNoiseReaction dryerNoiseReaction;

    @Enumerated(EnumType.STRING)
    @Column(name = "tools_reaction", length = 20)
    private @Nullable ToolsReaction toolsReaction;

    @Column(name = "grooming_behavior_notes", columnDefinition = "text")
    private @Nullable String groomingBehaviorNotes;

    @Column(nullable = false)
    private boolean growls;

    @Column(name = "shows_teeth", nullable = false)
    private boolean showsTeeth;

    @Column(nullable = false)
    private boolean bites;

    @Column(name = "air_snaps", nullable = false)
    private boolean airSnaps;

    @Column(name = "guards_body_area", nullable = false)
    private boolean guardsBodyArea;

    @Column(name = "fear_based_defense", nullable = false)
    private boolean fearBasedDefense;

    @Column(name = "aggression_notes", columnDefinition = "text")
    private @Nullable String aggressionNotes;

    @Column(name = "is_puppy", nullable = false)
    private boolean isPuppy;

    @Column(name = "is_senior", nullable = false)
    private boolean isSenior;

    @Column(name = "is_brachycephalic", nullable = false)
    private boolean isBrachycephalic;

    @Column(name = "has_epilepsy", nullable = false)
    private boolean hasEpilepsy;

    @Column(name = "has_heart_condition", nullable = false)
    private boolean hasHeartCondition;

    @Column(name = "dog_aggressive", nullable = false)
    private boolean dogAggressive;

    @Column(name = "separation_anxiety", nullable = false)
    private boolean separationAnxiety;

    @Column(name = "special_conditions_notes", columnDefinition = "text")
    private @Nullable String specialConditionsNotes;

    @Enumerated(EnumType.STRING)
    @Column(name = "dog_socialization", length = 20)
    private @Nullable DogSocialization dogSocialization;

    @Column(name = "socialization_notes", columnDefinition = "text")
    private @Nullable String socializationNotes;

    @Column(name = "allow_photos", nullable = false)
    private boolean allowPhotos;

    protected Pet() {
        this.clientId = 0L;
        this.name = "";
        this.species = null;
        this.active = true;
        this.vaccinationComplete = false;
        this.dewormingComplete = false;
        this.hasBittenBefore = false;
        this.requiresMuzzle = false;
        this.growls = false;
        this.showsTeeth = false;
        this.bites = false;
        this.airSnaps = false;
        this.guardsBodyArea = false;
        this.fearBasedDefense = false;
        this.isPuppy = false;
        this.isSenior = false;
        this.isBrachycephalic = false;
        this.hasEpilepsy = false;
        this.hasHeartCondition = false;
        this.dogAggressive = false;
        this.separationAnxiety = false;
        this.allowPhotos = false;
    }

    private Pet(Long clientId, Species species, Editable editable) {
        this.clientId = Objects.requireNonNull(clientId, "clientId");
        this.species = Objects.requireNonNull(species, "species");
        this.active = true;
        this.profilePhotoUrl = null;
        applyEditable(editable);
    }

    public static Pet registerForClient(Long clientId, Species species, Editable editable) {
        return new Pet(clientId, species, editable);
    }

    /**
     * Replaces every editable field (optional {@code null}/blank values clear the stored one). {@code clientId} and
     * {@code active} are untouched.
     *
     * @return the names of the fields whose value actually changed (empty when nothing changed)
     */
    public Set<String> update(Species species, Editable editable) {
        Objects.requireNonNull(species, "species");
        Objects.requireNonNull(editable, "editable");
        var changed = diff(species, editable);
        if (changed.isEmpty()) {
            return changed;
        }
        if (changed.contains("specieId")) {
            this.species = species;
        }
        applyEditable(editable);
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

    public @Nullable Long getAgeUnitId() {
        return ageUnit == null ? null : ageUnit.getId();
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

    public @Nullable String getProfilePhotoUrl() {
        return profilePhotoUrl;
    }

    /** @see PetProfilePhoto#versionOf */
    public @Nullable String getProfilePhotoVersion() {
        return PetProfilePhoto.versionOf(profilePhotoUrl);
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

    public @Nullable String getCurrentMedications() {
        return currentMedications;
    }

    public @Nullable ManipulationTolerance getManipulationPaws() {
        return manipulationPaws;
    }

    public @Nullable ManipulationTolerance getManipulationEars() {
        return manipulationEars;
    }

    public @Nullable ManipulationTolerance getManipulationMuzzle() {
        return manipulationMuzzle;
    }

    public @Nullable ManipulationTolerance getManipulationTail() {
        return manipulationTail;
    }

    public @Nullable ManipulationTolerance getManipulationBelly() {
        return manipulationBelly;
    }

    public @Nullable ManipulationTolerance getManipulationBack() {
        return manipulationBack;
    }

    public @Nullable String getManipulationNotes() {
        return manipulationNotes;
    }

    public @Nullable BathReaction getBathReaction() {
        return bathReaction;
    }

    public @Nullable DryerNoiseReaction getDryerNoiseReaction() {
        return dryerNoiseReaction;
    }

    public @Nullable ToolsReaction getToolsReaction() {
        return toolsReaction;
    }

    public @Nullable String getGroomingBehaviorNotes() {
        return groomingBehaviorNotes;
    }

    public boolean isGrowls() {
        return growls;
    }

    public boolean isShowsTeeth() {
        return showsTeeth;
    }

    public boolean isBites() {
        return bites;
    }

    public boolean isAirSnaps() {
        return airSnaps;
    }

    public boolean isGuardsBodyArea() {
        return guardsBodyArea;
    }

    public boolean isFearBasedDefense() {
        return fearBasedDefense;
    }

    public @Nullable String getAggressionNotes() {
        return aggressionNotes;
    }

    public boolean isPuppy() {
        return isPuppy;
    }

    public boolean isSenior() {
        return isSenior;
    }

    public boolean isBrachycephalic() {
        return isBrachycephalic;
    }

    public boolean isHasEpilepsy() {
        return hasEpilepsy;
    }

    public boolean isHasHeartCondition() {
        return hasHeartCondition;
    }

    public boolean isDogAggressive() {
        return dogAggressive;
    }

    public boolean isSeparationAnxiety() {
        return separationAnxiety;
    }

    public @Nullable String getSpecialConditionsNotes() {
        return specialConditionsNotes;
    }

    public @Nullable DogSocialization getDogSocialization() {
        return dogSocialization;
    }

    public @Nullable String getSocializationNotes() {
        return socializationNotes;
    }

    public boolean isAllowPhotos() {
        return allowPhotos;
    }

    private Set<String> diff(Species newSpecies, Editable editable) {
        var normalized = editable.normalized();
        var changed = new LinkedHashSet<String>();
        if (!this.name.equals(normalized.name())) {
            changed.add("name");
        }
        if (!getSpecieId().equals(newSpecies.getId())) {
            changed.add("specieId");
        }
        if (!Objects.equals(getBreedId(), idOf(normalized.breed()))) {
            changed.add("breedId");
        }
        if (!Objects.equals(getSexId(), idOf(normalized.sex()))) {
            changed.add("sexId");
        }
        if (!Objects.equals(getSizeId(), idOf(normalized.size()))) {
            changed.add("sizeId");
        }
        if (!Objects.equals(getCoatTypeId(), idOf(normalized.coatType()))) {
            changed.add("coatTypeId");
        }
        if (!Objects.equals(this.birthDate, normalized.birthDate())) {
            changed.add("birthDate");
        }
        if (!Objects.equals(this.ageValue, normalized.ageValue())) {
            changed.add("ageValue");
        }
        if (!Objects.equals(getAgeUnitId(), idOf(normalized.ageUnit()))) {
            changed.add("ageUnitId");
        }
        if (!Objects.equals(this.weightKg, normalized.weightKg())) {
            changed.add("weightKg");
        }
        if (!Objects.equals(this.color, normalized.color())) {
            changed.add("color");
        }
        if (!Objects.equals(this.notes, normalized.notes())) {
            changed.add("notes");
        }
        if (this.vaccinationComplete != normalized.vaccinationComplete()) {
            changed.add("vaccinationComplete");
        }
        if (this.dewormingComplete != normalized.dewormingComplete()) {
            changed.add("dewormingComplete");
        }
        if (this.hasBittenBefore != normalized.hasBittenBefore()) {
            changed.add("hasBittenBefore");
        }
        if (this.requiresMuzzle != normalized.requiresMuzzle()) {
            changed.add("requiresMuzzle");
        }
        if (!Objects.equals(this.sterilized, normalized.sterilized())) {
            changed.add("sterilized");
        }
        if (!Objects.equals(this.allergies, normalized.allergies())) {
            changed.add("allergies");
        }
        if (!Objects.equals(this.preexistingConditions, normalized.preexistingConditions())) {
            changed.add("preexistingConditions");
        }
        if (!Objects.equals(this.currentMedications, normalized.currentMedications())) {
            changed.add("currentMedications");
        }
        if (!Objects.equals(this.manipulationPaws, normalized.manipulationPaws())) {
            changed.add("manipulationPaws");
        }
        if (!Objects.equals(this.manipulationEars, normalized.manipulationEars())) {
            changed.add("manipulationEars");
        }
        if (!Objects.equals(this.manipulationMuzzle, normalized.manipulationMuzzle())) {
            changed.add("manipulationMuzzle");
        }
        if (!Objects.equals(this.manipulationTail, normalized.manipulationTail())) {
            changed.add("manipulationTail");
        }
        if (!Objects.equals(this.manipulationBelly, normalized.manipulationBelly())) {
            changed.add("manipulationBelly");
        }
        if (!Objects.equals(this.manipulationBack, normalized.manipulationBack())) {
            changed.add("manipulationBack");
        }
        if (!Objects.equals(this.manipulationNotes, normalized.manipulationNotes())) {
            changed.add("manipulationNotes");
        }
        if (!Objects.equals(this.bathReaction, normalized.bathReaction())) {
            changed.add("bathReaction");
        }
        if (!Objects.equals(this.dryerNoiseReaction, normalized.dryerNoiseReaction())) {
            changed.add("dryerNoiseReaction");
        }
        if (!Objects.equals(this.toolsReaction, normalized.toolsReaction())) {
            changed.add("toolsReaction");
        }
        if (!Objects.equals(this.groomingBehaviorNotes, normalized.groomingBehaviorNotes())) {
            changed.add("groomingBehaviorNotes");
        }
        if (this.growls != normalized.growls()) {
            changed.add("growls");
        }
        if (this.showsTeeth != normalized.showsTeeth()) {
            changed.add("showsTeeth");
        }
        if (this.bites != normalized.bites()) {
            changed.add("bites");
        }
        if (this.airSnaps != normalized.airSnaps()) {
            changed.add("airSnaps");
        }
        if (this.guardsBodyArea != normalized.guardsBodyArea()) {
            changed.add("guardsBodyArea");
        }
        if (this.fearBasedDefense != normalized.fearBasedDefense()) {
            changed.add("fearBasedDefense");
        }
        if (!Objects.equals(this.aggressionNotes, normalized.aggressionNotes())) {
            changed.add("aggressionNotes");
        }
        if (this.isPuppy != normalized.isPuppy()) {
            changed.add("isPuppy");
        }
        if (this.isSenior != normalized.isSenior()) {
            changed.add("isSenior");
        }
        if (this.isBrachycephalic != normalized.isBrachycephalic()) {
            changed.add("isBrachycephalic");
        }
        if (this.hasEpilepsy != normalized.hasEpilepsy()) {
            changed.add("hasEpilepsy");
        }
        if (this.hasHeartCondition != normalized.hasHeartCondition()) {
            changed.add("hasHeartCondition");
        }
        if (this.dogAggressive != normalized.dogAggressive()) {
            changed.add("dogAggressive");
        }
        if (this.separationAnxiety != normalized.separationAnxiety()) {
            changed.add("separationAnxiety");
        }
        if (!Objects.equals(this.specialConditionsNotes, normalized.specialConditionsNotes())) {
            changed.add("specialConditionsNotes");
        }
        if (!Objects.equals(this.dogSocialization, normalized.dogSocialization())) {
            changed.add("dogSocialization");
        }
        if (!Objects.equals(this.socializationNotes, normalized.socializationNotes())) {
            changed.add("socializationNotes");
        }
        if (this.allowPhotos != normalized.allowPhotos()) {
            changed.add("allowPhotos");
        }
        if (!Objects.equals(this.profilePhotoUrl, normalized.profilePhotoUrl())) {
            changed.add("profilePhotoUrl");
        }
        return changed;
    }

    private void applyEditable(Editable editable) {
        var normalized = editable.normalized();
        this.name = normalized.name();
        this.breed = normalized.breed();
        this.sex = normalized.sex();
        this.size = normalized.size();
        this.coatType = normalized.coatType();
        this.birthDate = normalized.birthDate();
        this.ageValue = normalized.ageValue();
        this.ageUnit = normalized.ageUnit();
        this.weightKg = normalized.weightKg();
        this.color = normalized.color();
        this.notes = normalized.notes();
        this.vaccinationComplete = normalized.vaccinationComplete();
        this.dewormingComplete = normalized.dewormingComplete();
        this.hasBittenBefore = normalized.hasBittenBefore();
        this.requiresMuzzle = normalized.requiresMuzzle();
        this.sterilized = normalized.sterilized();
        this.allergies = normalized.allergies();
        this.preexistingConditions = normalized.preexistingConditions();
        this.currentMedications = normalized.currentMedications();
        this.manipulationPaws = normalized.manipulationPaws();
        this.manipulationEars = normalized.manipulationEars();
        this.manipulationMuzzle = normalized.manipulationMuzzle();
        this.manipulationTail = normalized.manipulationTail();
        this.manipulationBelly = normalized.manipulationBelly();
        this.manipulationBack = normalized.manipulationBack();
        this.manipulationNotes = normalized.manipulationNotes();
        this.bathReaction = normalized.bathReaction();
        this.dryerNoiseReaction = normalized.dryerNoiseReaction();
        this.toolsReaction = normalized.toolsReaction();
        this.groomingBehaviorNotes = normalized.groomingBehaviorNotes();
        this.growls = normalized.growls();
        this.showsTeeth = normalized.showsTeeth();
        this.bites = normalized.bites();
        this.airSnaps = normalized.airSnaps();
        this.guardsBodyArea = normalized.guardsBodyArea();
        this.fearBasedDefense = normalized.fearBasedDefense();
        this.aggressionNotes = normalized.aggressionNotes();
        this.isPuppy = normalized.isPuppy();
        this.isSenior = normalized.isSenior();
        this.isBrachycephalic = normalized.isBrachycephalic();
        this.hasEpilepsy = normalized.hasEpilepsy();
        this.hasHeartCondition = normalized.hasHeartCondition();
        this.dogAggressive = normalized.dogAggressive();
        this.separationAnxiety = normalized.separationAnxiety();
        this.specialConditionsNotes = normalized.specialConditionsNotes();
        this.dogSocialization = normalized.dogSocialization();
        this.socializationNotes = normalized.socializationNotes();
        this.allowPhotos = normalized.allowPhotos();
        this.profilePhotoUrl = normalized.profilePhotoUrl();
    }

    private static @Nullable Long idOf(@Nullable Object catalog) {
        return switch (catalog) {
            case Breed b -> b.getId();
            case Sex s -> s.getId();
            case PetSize s -> s.getId();
            case CoatType c -> c.getId();
            case AgeUnit a -> a.getId();
            case null -> null;
            default -> throw new IllegalArgumentException("unsupported catalog type");
        };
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

    /** Editable pet profile (everything except {@code clientId} and {@code active}). */
    public record Editable(
            String name,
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
            @Nullable String currentMedications,
            @Nullable ManipulationTolerance manipulationPaws,
            @Nullable ManipulationTolerance manipulationEars,
            @Nullable ManipulationTolerance manipulationMuzzle,
            @Nullable ManipulationTolerance manipulationTail,
            @Nullable ManipulationTolerance manipulationBelly,
            @Nullable ManipulationTolerance manipulationBack,
            @Nullable String manipulationNotes,
            @Nullable BathReaction bathReaction,
            @Nullable DryerNoiseReaction dryerNoiseReaction,
            @Nullable ToolsReaction toolsReaction,
            @Nullable String groomingBehaviorNotes,
            boolean growls,
            boolean showsTeeth,
            boolean bites,
            boolean airSnaps,
            boolean guardsBodyArea,
            boolean fearBasedDefense,
            @Nullable String aggressionNotes,
            boolean isPuppy,
            boolean isSenior,
            boolean isBrachycephalic,
            boolean hasEpilepsy,
            boolean hasHeartCondition,
            boolean dogAggressive,
            boolean separationAnxiety,
            @Nullable String specialConditionsNotes,
            @Nullable DogSocialization dogSocialization,
            @Nullable String socializationNotes,
            boolean allowPhotos,
            @Nullable String profilePhotoUrl,
            @Nullable String notes) {

        Editable normalized() {
            requireAgePair(ageValue, ageUnit);
            return new Editable(
                    requireName(name),
                    breed,
                    sex,
                    size,
                    coatType,
                    birthDate,
                    ageValue,
                    ageUnit,
                    weightKg,
                    blankToNull(color, 80),
                    vaccinationComplete,
                    dewormingComplete,
                    hasBittenBefore,
                    requiresMuzzle,
                    sterilized,
                    blankToNull(allergies, Integer.MAX_VALUE),
                    blankToNull(preexistingConditions, Integer.MAX_VALUE),
                    blankToNull(currentMedications, Integer.MAX_VALUE),
                    manipulationPaws,
                    manipulationEars,
                    manipulationMuzzle,
                    manipulationTail,
                    manipulationBelly,
                    manipulationBack,
                    blankToNull(manipulationNotes, Integer.MAX_VALUE),
                    bathReaction,
                    dryerNoiseReaction,
                    toolsReaction,
                    blankToNull(groomingBehaviorNotes, Integer.MAX_VALUE),
                    growls,
                    showsTeeth,
                    bites,
                    airSnaps,
                    guardsBodyArea,
                    fearBasedDefense,
                    blankToNull(aggressionNotes, Integer.MAX_VALUE),
                    isPuppy,
                    isSenior,
                    isBrachycephalic,
                    hasEpilepsy,
                    hasHeartCondition,
                    dogAggressive,
                    separationAnxiety,
                    blankToNull(specialConditionsNotes, Integer.MAX_VALUE),
                    dogSocialization,
                    blankToNull(socializationNotes, Integer.MAX_VALUE),
                    allowPhotos,
                    PetProfilePhoto.normalize(profilePhotoUrl),
                    blankToNull(notes, Integer.MAX_VALUE));
        }
    }
}
