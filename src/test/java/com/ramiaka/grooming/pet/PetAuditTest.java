package com.ramiaka.grooming.pet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.ramiaka.grooming.audit.AuditAction;
import com.ramiaka.grooming.audit.AuditRecorder;
import com.ramiaka.grooming.catalog.model.species.Species;
import com.ramiaka.grooming.catalog.repository.ageunit.AgeUnitRepository;
import com.ramiaka.grooming.catalog.repository.breed.BreedRepository;
import com.ramiaka.grooming.catalog.repository.coattype.CoatTypeRepository;
import com.ramiaka.grooming.catalog.repository.petsize.PetSizeRepository;
import com.ramiaka.grooming.catalog.repository.sex.SexRepository;
import com.ramiaka.grooming.catalog.repository.species.SpeciesRepository;
import com.ramiaka.grooming.client.ClientApi;
import com.ramiaka.grooming.client.ClientContact;
import com.ramiaka.grooming.pet.controller.dto.UpdatePetRequest;
import com.ramiaka.grooming.pet.model.pet.Pet;
import com.ramiaka.grooming.pet.repository.pet.PetRepository;
import com.ramiaka.grooming.pet.service.impl.PetServiceImpl;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

/** R14 — audit events carry field names and ids only, and are skipped for no-ops (CA-14). */
class PetAuditTest {

    private static final long PET_ID = 55L;
    private static final long CLIENT_ID = 10L;
    private static final long SPECIE_ID = 1L;

    private final PetRepository pets = mock(PetRepository.class);
    private final SpeciesRepository species = mock(SpeciesRepository.class);
    private final BreedRepository breeds = mock(BreedRepository.class);
    private final SexRepository sexes = mock(SexRepository.class);
    private final PetSizeRepository sizes = mock(PetSizeRepository.class);
    private final CoatTypeRepository coatTypes = mock(CoatTypeRepository.class);
    private final AgeUnitRepository ageUnits = mock(AgeUnitRepository.class);
    private final AuditRecorder audit = mock(AuditRecorder.class);
    private final ClientApi clientApi = mock(ClientApi.class);
    private final PetServiceImpl service =
            new PetServiceImpl(pets, species, breeds, sexes, sizes, coatTypes, ageUnits, audit, clientApi);

    private Species specie;
    private Pet pet;
    private String version;

    @BeforeEach
    void setUp() {
        specie = mock(Species.class);
        given(specie.getId()).willReturn(SPECIE_ID);
        given(specie.isActive()).willReturn(true);
        pet = Pet.registerForClient(
                CLIENT_ID, "Luna", specie, null, null, null, null, null, null, null, null, null, true, true, false,
                false, null, null, null, null);
        var updatedAt = Instant.parse("2026-11-27T22:51:03.123456Z").truncatedTo(ChronoUnit.MICROS);
        ReflectionTestUtils.setField(pet, "id", PET_ID);
        ReflectionTestUtils.setField(pet, "updatedAt", updatedAt);
        version = updatedAt.toString();
        given(pets.findByIdForUpdate(PET_ID)).willReturn(Optional.of(pet));
        given(clientApi.findContactsByIds(List.of(CLIENT_ID)))
                .willReturn(Map.of(CLIENT_ID, new ClientContact(CLIENT_ID, "Ana Pérez", "3001234567")));
    }

    private UpdatePetRequest request(String name, boolean vaccinationComplete) {
        return new UpdatePetRequest(
                name,
                SPECIE_ID,
                null,
                null,
                null,
                null,
                null,
                null,
                vaccinationComplete,
                true,
                false,
                false,
                null,
                version);
    }

    @Test
    @SuppressWarnings("unchecked")
    void updateAuditsOnlyTheNamesOfTheChangedFields_CA14_R14() {
        service.update(PET_ID, request("Rocky", false));

        var metadata = ArgumentCaptor.forClass(Map.class);
        verify(audit).record(eq(AuditAction.UPDATED), eq("Pet"), eq(PET_ID), metadata.capture());
        assertThat(metadata.getValue()).containsOnlyKeys("changedFields");
        assertThat((List<String>) metadata.getValue().get("changedFields"))
                .containsExactly("name", "vaccinationComplete");
        assertThat(metadata.getValue().toString()).doesNotContain("Rocky", "Luna");
    }

    @Test
    void noOpUpdateEmitsNoAuditEvent_CA11_CA14() {
        service.update(PET_ID, request("Luna", true));

        verifyNoInteractions(audit);
    }

    @Test
    void deactivateAndReactivateAuditIdsOnly_CA14_R14() {
        service.deactivate(PET_ID, version);
        verify(audit).record(eq(AuditAction.DEACTIVATED), eq("Pet"), eq(PET_ID), eq(Map.of()));

        var reactivateVersion = pet.versionToken();
        service.reactivate(PET_ID, reactivateVersion);
        verify(audit).record(eq(AuditAction.REACTIVATED), eq("Pet"), eq(PET_ID), eq(Map.of()));
    }

    @Test
    void idempotentActivationEmitsNoAuditEvent_CA12_CA14() {
        service.reactivate(PET_ID, "2020-01-01T00:00:00Z");

        verifyNoInteractions(audit);
        verify(pets, never()).flush();
        assertThat(pet.isActive()).isTrue();
    }
}
