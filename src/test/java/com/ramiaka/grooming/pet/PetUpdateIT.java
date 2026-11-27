package com.ramiaka.grooming.pet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import org.junit.jupiter.api.Test;

class PetUpdateIT extends PetEditITSupport {

    @Test
    void rejectsRequestsWithoutToken_CA3() throws Exception {
        var owner = insertClient(scope, "SinToken");
        var id = insertPet(owner, "Rocky");

        putWithoutToken(path(id), json(editableCopy(id))).andExpect(status().isUnauthorized());
    }

    @Test
    void updatesAndNormalizesInput_CA4() throws Exception {
        var owner = insertClient(scope, "Dueño");
        var id = insertPet(owner, "Original");
        var clientIdBefore = detail(id).get("clientId");
        var before = versionOf(id);
        var body = editableCopy(id);
        body.put("name", "  Luna  ");
        body.put("color", " Negro ");
        body.put("notes", " Prefiere WhatsApp ");
        body.put("sexId", SEX_FEMALE);
        body.put("sizeId", SIZE_MEDIUM);
        body.put("coatTypeId", COAT_SHORT);
        body.put("vaccinationComplete", true);
        body.put("dewormingComplete", true);

        var response = putAuthorized(path(id), json(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Luna"))
                .andExpect(jsonPath("$.color").value("Negro"))
                .andExpect(jsonPath("$.notes").value("Prefiere WhatsApp"))
                .andExpect(jsonPath("$.sexId").value(SEX_FEMALE))
                .andExpect(jsonPath("$.clientId").value(owner))
                .andExpect(jsonPath("$.active").value(true))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String returned = JsonPath.read(response, "$.version");
        assertThat(returned).isNotEqualTo(before).isEqualTo(versionOf(id));
        assertThat(detail(id).get("clientId")).isEqualTo(clientIdBefore);
    }

    @Test
    void replacesOptionalFieldsAndIgnoresActive_CA5() throws Exception {
        var owner = insertClient(scope, "Dueño");
        var id = insertPet(owner, "Reemplazo", SPECIE_DOG, BREED_GOLDEN, true, false, false);
        setPetCatalogRefs(id, SPECIE_DOG, BREED_GOLDEN, SEX_FEMALE, SIZE_MEDIUM, COAT_SHORT);
        setPetOptionalFields(id, "Negro", "Nota vieja", true, true);

        var body = editableCopy(id);
        body.remove("breedId");
        body.put("sexId", null);
        body.put("sizeId", null);
        body.put("coatTypeId", null);
        body.put("color", null);
        body.put("notes", null);
        body.put("sterilized", null);
        body.put("active", false);
        body.put("clientId", Long.MAX_VALUE);

        putAuthorized(path(id), json(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.clientId").value(owner));

        var after = detail(id);
        assertThat(after)
                .doesNotContainKeys("breedId", "sexId", "sizeId", "coatTypeId", "color", "notes", "sterilized")
                .containsEntry("active", true);
        assertThat(((Number) after.get("clientId")).longValue()).isEqualTo(owner);
    }

    @Test
    void staleVersionIs409AndNothingIsPersisted_CA6() throws Exception {
        var owner = insertClient(scope, "Dueño");
        var id = insertPet(owner, "Concurrente");
        var body = editableCopy(id);
        var originalName = detail(id).get("name");
        var first = editableCopy(id);
        first.put("name", "Primera");
        putAuthorized(path(id), json(first)).andExpect(status().isOk());

        body.put("name", "Segunda");
        putAuthorized(path(id), json(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONCURRENT_MODIFICATION"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());

        assertThat(detail(id)).containsEntry("name", "Primera");
        assertThat(originalName).isNotEqualTo("Primera");
    }

    @Test
    void missingBlankOrMalformedVersionIs400_CA7() throws Exception {
        var owner = insertClient(scope, "Dueño");
        var id = insertPet(owner, "Version");
        var missing = editableCopy(id);
        missing.remove("version");
        var blank = editableCopy(id);
        blank.put("version", "  ");
        var malformed = editableCopy(id);
        malformed.put("version", "3");
        var notIso = editableCopy(id);
        notIso.put("version", "27/11/2026");

        for (var body : List.of(missing, blank, malformed, notIso)) {
            putAuthorized(path(id), json(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.traceId").isNotEmpty())
                    .andExpect(jsonPath("$.errors[0].field").value("version"));
        }
    }

    @Test
    void reportsFieldErrorsPerField_CA8() throws Exception {
        var owner = insertClient(scope, "Dueño");
        var id = insertPet(owner, "Validacion");
        var body = editableCopy(id);
        body.put("name", " ");
        body.put("specieId", null);
        body.put("color", "x".repeat(81));
        body.put("vaccinationComplete", null);
        body.put("dewormingComplete", null);
        body.put("hasBittenBefore", null);
        body.put("requiresMuzzle", null);

        var response = putAuthorized(path(id), json(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.traceId").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();

        List<String> fields = JsonPath.read(response, "$.errors[*].field");
        assertThat(fields)
                .contains(
                        "name",
                        "specieId",
                        "color",
                        "vaccinationComplete",
                        "dewormingComplete",
                        "hasBittenBefore",
                        "requiresMuzzle");
    }

    @Test
    void catalogAndBreedRules_CA9() throws Exception {
        var owner = insertClient(scope, "Dueño");
        var id = insertPet(owner, "Catalogo");
        var inactiveBreed = insertBreed(SPECIE_DOG, false);
        var inactiveSex = insertSex(false);

        var mismatch = editableCopy(id);
        mismatch.put("breedId", BREED_CAT_PERSA);
        putAuthorized(path(id), json(mismatch))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("BREED_SPECIES_MISMATCH"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());

        var unknown = editableCopy(id);
        unknown.put("breedId", Long.MAX_VALUE);
        var inactive = editableCopy(id);
        inactive.put("breedId", inactiveBreed);
        var inactiveSexBody = editableCopy(id);
        inactiveSexBody.put("sexId", inactiveSex);

        for (var body : List.of(unknown, inactive, inactiveSexBody)) {
            putAuthorized(path(id), json(body))
                    .andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.code").value("CATALOG_ENTRY_NOT_FOUND"))
                    .andExpect(jsonPath("$.traceId").isNotEmpty());
        }

        setPetCatalogRefs(id, SPECIE_DOG, inactiveBreed, inactiveSex, null, null);
        var keep = editableCopy(id);
        keep.put("name", "SigueIgual");
        putAuthorized(path(id), json(keep))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.breedId").value(inactiveBreed))
                .andExpect(jsonPath("$.sexId").value(inactiveSex));

        var activeBreed = insertBreed(SPECIE_DOG, true);
        var change = editableCopy(id);
        change.put("breedId", activeBreed);
        putAuthorized(path(id), json(change))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.breedId").value(activeBreed));
    }

    @Test
    void editingAnInactivePetKeepsItInactive_CA10() throws Exception {
        var owner = insertClient(scope, "Dueño");
        var id = insertPet(owner, "Inactiva", SPECIE_DOG, null, false, false, false);
        var body = editableCopy(id);
        body.put("name", "SigueInactiva");

        putAuthorized(path(id), json(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.name").value("SigueInactiva"));
    }

    @Test
    void updateWithoutRealChangesKeepsTheVersion_CA11() throws Exception {
        var owner = insertClient(scope, "Dueño");
        var id = insertPet(owner, "SinCambios");
        var before = versionOf(id);

        putAuthorized(path(id), json(editableCopy(id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(before));

        assertThat(versionOf(id)).isEqualTo(before);
    }
}
