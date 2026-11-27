package com.ramiaka.grooming.pet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import org.junit.jupiter.api.Test;

class PetActivationIT extends PetEditITSupport {

    private static final String STALE_BUT_VALID = "2020-01-01T00:00:00Z";

    private List<Number> listedIds(long ownerId, String status) throws Exception {
        var body = getAuthorized(PETS, "clientId", String.valueOf(ownerId), "status", status)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.content[*].id");
    }

    @Test
    void rejectsRequestsWithoutToken_CA3() throws Exception {
        var owner = insertClient(scope, "SinToken");
        var id = insertPet(owner, "Rocky");
        var body = versionBody(versionOf(id));

        postWithoutToken(deactivatePath(id), body).andExpect(status().isUnauthorized());
        postWithoutToken(reactivatePath(id), body).andExpect(status().isUnauthorized());
    }

    @Test
    void missingBlankOrMalformedVersionIs400_CA7() throws Exception {
        var owner = insertClient(scope, "Dueño");
        var id = insertPet(owner, "Version");

        for (var path : List.of(deactivatePath(id), reactivatePath(id))) {
            for (var body : List.of("{}", "{\"version\":\"\"}", "{\"version\":\"  \"}", "{\"version\":\"abc\"}")) {
                postAuthorized(path, body)
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                        .andExpect(jsonPath("$.traceId").isNotEmpty())
                        .andExpect(jsonPath("$.errors[0].field").value("version"));
            }
        }
    }

    @Test
    void deactivateHidesFromDefaultList_CA12() throws Exception {
        var owner = insertClient(scope, "Dueño");
        var id = insertPet(owner, "Desactivar");
        var before = versionOf(id);

        var response = postAuthorized(deactivatePath(id), versionBody(before))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.active").value(false))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String after = JsonPath.read(response, "$.version");
        assertThat(after).isNotEqualTo(before).isEqualTo(versionOf(id));
        assertThat(listedIds(owner, "ACTIVE")).extracting(Number::longValue).doesNotContain(id);
        assertThat(listedIds(owner, "INACTIVE")).extracting(Number::longValue).containsExactly(id);
    }

    @Test
    void reactivateReturnsThePetToTheDefaultList_CA12() throws Exception {
        var owner = insertClient(scope, "Dueño");
        var id = insertPet(owner, "Reactivar", SPECIE_DOG, null, false, false, false);
        var before = versionOf(id);

        postAuthorized(reactivatePath(id), versionBody(before))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.version").value(org.hamcrest.Matchers.not(before)));

        assertThat(listedIds(owner, "ACTIVE")).extracting(Number::longValue).containsExactly(id);
    }

    @Test
    void actionsAreIdempotentAndSkipVersionValidation_CA12() throws Exception {
        var owner = insertClient(scope, "Dueño");
        var inactive = insertPet(owner, "Inactivo", SPECIE_DOG, null, false, false, false);
        var active = insertPet(owner, "Activo");
        var inactiveVersion = versionOf(inactive);
        var activeVersion = versionOf(active);

        postAuthorized(deactivatePath(inactive), versionBody(STALE_BUT_VALID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.version").value(inactiveVersion));
        postAuthorized(reactivatePath(active), versionBody(STALE_BUT_VALID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.version").value(activeVersion));

        assertThat(versionOf(inactive)).isEqualTo(inactiveVersion);
        assertThat(versionOf(active)).isEqualTo(activeVersion);
    }

    @Test
    void doubleDeactivationWithTheSameVersionAnswers200Twice_CA12() throws Exception {
        var owner = insertClient(scope, "Dueño");
        var id = insertPet(owner, "DobleToque");
        var body = versionBody(versionOf(id));

        postAuthorized(deactivatePath(id), body).andExpect(status().isOk());
        postAuthorized(deactivatePath(id), body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void staleVersionOnARealTransitionIs409AndUnknownIdIs404_CA13() throws Exception {
        var owner = insertClient(scope, "Dueño");
        var active = insertPet(owner, "Activo");
        var inactive = insertPet(owner, "Inactivo", SPECIE_DOG, null, false, false, false);

        postAuthorized(deactivatePath(active), versionBody(STALE_BUT_VALID))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONCURRENT_MODIFICATION"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
        postAuthorized(reactivatePath(inactive), versionBody(STALE_BUT_VALID))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONCURRENT_MODIFICATION"));
        assertThat(detail(active)).containsEntry("active", true);
        assertThat(detail(inactive)).containsEntry("active", false);

        for (var path : List.of(deactivatePath(Long.MAX_VALUE), reactivatePath(Long.MAX_VALUE))) {
            postAuthorized(path, versionBody(STALE_BUT_VALID))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("PET_NOT_FOUND"))
                    .andExpect(jsonPath("$.traceId").isNotEmpty());
        }
    }

    @Test
    void nonNumericIdIs400_CA7() throws Exception {
        postAuthorized(PETS + "/abc/deactivate", versionBody(STALE_BUT_VALID))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("id"));
    }
}
