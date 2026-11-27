package com.ramiaka.grooming.pet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class PetDetailIT extends PetEditITSupport {

    @Test
    void returnsFullDetailWithOptionalFieldsOnlyWhenPresent_CA1() throws Exception {
        var owner = insertClient(scope, "Dueño");
        var full = insertPet(owner, "Luna", SPECIE_DOG, BREED_GOLDEN, true, false, false);
        setPetCatalogRefs(full, SPECIE_DOG, BREED_GOLDEN, SEX_FEMALE, SIZE_MEDIUM, COAT_SHORT);
        setPetOptionalFields(full, "Negro", "Prefiere baño suave", true, true);

        var minimal = insertPet(owner, "Minima", SPECIE_DOG, null, true, false, false);

        getAuthorized(path(full))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(full))
                .andExpect(jsonPath("$.clientId").value(owner))
                .andExpect(jsonPath("$.clientName").value(scope + " Dueño"))
                .andExpect(jsonPath("$.name").value("Luna"))
                .andExpect(jsonPath("$.specieId").value(SPECIE_DOG))
                .andExpect(jsonPath("$.breedId").value(BREED_GOLDEN))
                .andExpect(jsonPath("$.sexId").value(SEX_FEMALE))
                .andExpect(jsonPath("$.sizeId").value(SIZE_MEDIUM))
                .andExpect(jsonPath("$.coatTypeId").value(COAT_SHORT))
                .andExpect(jsonPath("$.color").value("Negro"))
                .andExpect(jsonPath("$.notes").value("Prefiere baño suave"))
                .andExpect(jsonPath("$.vaccinationComplete").value(true))
                .andExpect(jsonPath("$.dewormingComplete").value(true))
                .andExpect(jsonPath("$.hasBittenBefore").value(false))
                .andExpect(jsonPath("$.requiresMuzzle").value(false))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.version").isNotEmpty());

        var minimalDetail = detail(minimal);
        assertThat(minimalDetail)
                .containsKeys(
                        "id",
                        "clientId",
                        "clientName",
                        "name",
                        "specieId",
                        "vaccinationComplete",
                        "dewormingComplete",
                        "hasBittenBefore",
                        "requiresMuzzle",
                        "active",
                        "version")
                .doesNotContainKeys("breedId", "sexId", "sizeId", "coatTypeId", "color", "notes", "sterilized");
        assertThat(Instant.parse((String) minimalDetail.get("version"))).isNotNull();
    }

    @Test
    void alsoReturnsInactivePets_CA1() throws Exception {
        var owner = insertClient(scope, "Dueño");
        var inactive = insertPet(owner, "Inactiva", SPECIE_DOG, null, false, false, false);

        getAuthorized(path(inactive))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void unknownIdIs404AndNonNumericIdIs400_CA2() throws Exception {
        getAuthorized(path(Long.MAX_VALUE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PET_NOT_FOUND"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());

        getAuthorized(PETS + "/abc")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.traceId").isNotEmpty())
                .andExpect(jsonPath("$.errors[0].field").value("id"));
    }

    @Test
    void rejectsRequestsWithoutToken_CA3() throws Exception {
        var owner = insertClient(scope, "SinToken");
        var id = insertPet(owner, "Rocky");

        getWithoutToken(path(id)).andExpect(status().isUnauthorized());
    }
}
