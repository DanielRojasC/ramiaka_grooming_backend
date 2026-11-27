package com.ramiaka.grooming.pet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.ramiaka.grooming.shared.web.ApiPaths;
import com.ramiaka.grooming.support.DirectoryITSupport;
import jakarta.persistence.EntityManagerFactory;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

class PetListIT extends DirectoryITSupport {

    private static final String PETS = ApiPaths.PETS;

    @Autowired
    EntityManagerFactory entityManagerFactory;

    private List<Number> idsOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.content[*].id");
    }

    private List<String> namesOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.content[*].name");
    }

    private void assertMatches(ResultActions result, Long... expectedIds) throws Exception {
        assertThat(idsOf(result.andExpect(status().isOk())))
                .extracting(Number::longValue)
                .containsExactlyInAnyOrder(expectedIds);
    }

    @Test
    void listsPetsWithSummaryFieldsAndDefaultOrder_CA9() throws Exception {
        var owner = insertClient("Ana", "Pérez" + scope, "3105550001", null, null, null, true);
        var coco = insertPet(owner, "coco", SPECIE_DOG, BREED_GOLDEN, true, true, true);
        var alba = insertPet(owner, "Alba", SPECIE_DOG, null, true, false, false);
        var bruno = insertPet(owner, "bruno");

        var result = getAuthorized(PETS, "clientId", String.valueOf(owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.totalElements").value(3));
        assertThat(idsOf(result)).extracting(Number::longValue).containsExactly(alba, bruno, coco);

        var body = result.andReturn().getResponse().getContentAsString();
        List<Map<String, Object>> cocoRows = JsonPath.read(body, "$.content[?(@.id==" + coco + ")]");
        List<Map<String, Object>> albaRows = JsonPath.read(body, "$.content[?(@.id==" + alba + ")]");
        assertThat(cocoRows.getFirst())
                .containsOnlyKeys(
                        "id",
                        "name",
                        "specieId",
                        "specieName",
                        "breedId",
                        "breedName",
                        "clientId",
                        "clientName",
                        "clientPhone",
                        "hasBittenBefore",
                        "requiresMuzzle",
                        "active",
                        "version")
                .containsEntry("specieName", catalogName("specie", SPECIE_DOG))
                .containsEntry("breedName", catalogName("breeds", BREED_GOLDEN))
                .containsEntry("clientName", "Ana Pérez" + scope)
                .containsEntry("clientPhone", "3105550001")
                .containsEntry("hasBittenBefore", true)
                .containsEntry("requiresMuzzle", true)
                .containsEntry("active", true);
        List<String> listedVersions = JsonPath.read(body, "$.content[?(@.id==" + coco + ")].version");
        assertThat(listedVersions).isNotEmpty();
        assertThat(Instant.parse(listedVersions.getFirst())).isNotNull();
        assertThat(albaRows.getFirst())
                .doesNotContainKeys("breedId", "breedName")
                .containsEntry("hasBittenBefore", false);

        assertThat(namesOf(getAuthorized(PETS, "clientId", String.valueOf(owner), "sort", "name,desc")))
                .containsExactly("coco", "bruno", "Alba");
        getAuthorized(PETS, "clientId", String.valueOf(owner), "sort", "createdAt,asc")
                .andExpect(status().isOk());
        assertThat(namesOf(getAuthorized(PETS, "clientId", String.valueOf(owner), "sort", "weightKg,desc")))
                .containsExactly("Alba", "bruno", "coco");
    }

    @Test
    void rejectsRequestsWithoutToken_CA3() throws Exception {
        getWithoutToken(PETS).andExpect(status().isUnauthorized());
    }

    @Test
    void searchMatchesPetSpeciesBreedAndOwnerData_CA10() throws Exception {
        var ownerFirst = "Laura" + randomLetters(8);
        var ownerLast = "Gómez" + randomLetters(8);
        var primary = "310" + uniqueDigits(7);
        var secondary = "601" + uniqueDigits(7);
        var owner = insertClient(ownerFirst, ownerLast, primary, secondary, null, null, true);
        var petName = "Rocky" + randomLetters(8);
        var pet = insertPet(owner, petName);
        var other = insertClient("Otro", "Dueño" + scope);
        insertPet(other, "Firulais" + scope);
        var ownerId = String.valueOf(owner);

        assertMatches(getAuthorized(PETS, "q", petName.toUpperCase()), pet);
        assertMatches(getAuthorized(PETS, "q", ownerFirst + " " + ownerLast), pet);
        assertMatches(getAuthorized(PETS, "q", ownerLast.toLowerCase()), pet);
        assertMatches(getAuthorized(PETS, "q", primary.substring(0, 3) + " " + primary.substring(3)), pet);
        assertMatches(getAuthorized(PETS, "q", secondary.substring(0, 3) + "-" + secondary.substring(3)), pet);
        // Species and breed names are shared with legacy rows, so scope them to the owner (AND with clientId).
        assertMatches(
                getAuthorized(
                        PETS,
                        "clientId",
                        ownerId,
                        "q",
                        catalogName("specie", SPECIE_DOG).toUpperCase()),
                pet);
        assertMatches(
                getAuthorized(
                        PETS,
                        "clientId",
                        ownerId,
                        "q",
                        catalogName("breeds", BREED_GOLDEN).toLowerCase()),
                pet);
    }

    @Test
    void petMatchingSeveralCriteriaAppearsOnce_CA10() throws Exception {
        var shared = "Rex" + randomLetters(8);
        var owner = insertClient(shared, "Dueño");
        var pet = insertPet(owner, shared);

        var result = getAuthorized(PETS, "q", shared).andExpect(status().isOk());
        assertThat(idsOf(result)).extracting(Number::longValue).containsExactly(pet);
        result.andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void blankSearchMeansNoFilterAndBadLengthIsRejected_CA6() throws Exception {
        getAuthorized(PETS).andExpect(status().isOk());
        getAuthorized(PETS, "q", "  ").andExpect(status().isOk());
        for (var invalid : List.of("a", " a ", "x".repeat(101))) {
            getAuthorized(PETS, "q", invalid)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.errors[0].field").value("q"));
        }
    }

    @Test
    void statusFiltersByPetActiveFlagAndDefaultsToActive_CA7() throws Exception {
        var owner = insertClient(scope, "Dueño");
        var active = insertPet(owner, "Activa");
        var inactive = insertPet(owner, "Inactiva", SPECIE_DOG, null, false, false, false);
        var ownerId = String.valueOf(owner);

        assertMatches(getAuthorized(PETS, "clientId", ownerId), active);
        assertMatches(getAuthorized(PETS, "clientId", ownerId, "status", "ACTIVE"), active);
        assertMatches(getAuthorized(PETS, "clientId", ownerId, "status", "INACTIVE"), inactive);
        assertMatches(getAuthorized(PETS, "clientId", ownerId, "status", "ALL"), active, inactive);

        getAuthorized(PETS, "status", "BOGUS")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value("status"));
    }

    @Test
    void clientIdRestrictsAndCombinesWithSearch_CA11() throws Exception {
        var ownerA = insertClient(scope, "Uno");
        var ownerB = insertClient(scope, "Dos");
        var luna = insertPet(ownerA, "Luna" + scope);
        var sol = insertPet(ownerA, "Sol");
        insertPet(ownerB, "Luna" + scope + "b");

        assertMatches(getAuthorized(PETS, "clientId", String.valueOf(ownerA)), luna, sol);
        assertMatches(getAuthorized(PETS, "clientId", String.valueOf(ownerA), "q", "luna" + scope), luna);
        getAuthorized(PETS, "clientId", "9999999999")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.page.totalElements").value(0));
        getAuthorized(PETS, "clientId", "abc")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.traceId").isNotEmpty())
                .andExpect(jsonPath("$.errors[0].field").value("clientId"));
    }

    @Test
    void inactiveOwnerDoesNotHideItsActivePets_CA12() throws Exception {
        var owner = insertClient(scope, "Inactivo", "3" + uniqueDigits(9), null, null, null, false);
        var pet = insertPet(owner, "Visible");

        assertMatches(getAuthorized(PETS, "clientId", String.valueOf(owner)), pet);
        assertMatches(getAuthorized(PETS, "q", scope), pet);
    }

    @Test
    void aPageOfTwentyPetsDoesNotQueryPerRow_CA13() throws Exception {
        for (var i = 0; i < 20; i++) {
            var owner = insertClient(scope + i, "Dueño");
            insertPet(owner, "Mascota" + i, SPECIE_DOG, i % 2 == 0 ? BREED_GOLDEN : null, true, false, false);
        }
        var statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();

        var result = getAuthorized(PETS, "sort", "createdAt,desc", "size", "20").andExpect(status().isOk());

        var clientIds = (List<Number>)
                JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.content[*].clientId");
        assertThat(clientIds).hasSize(20).doesNotHaveDuplicates();
        // count + page (species/breed fetched) + owners in one batch
        assertThat(statistics.getPrepareStatementCount()).isLessThanOrEqualTo(3);
    }
}
