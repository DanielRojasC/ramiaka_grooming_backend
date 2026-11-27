package com.ramiaka.grooming.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.ramiaka.grooming.shared.web.ApiPaths;
import java.util.List;
import org.junit.jupiter.api.Test;

class ClientActivationIT extends ClientEditITSupport {

    private static final String STALE_BUT_VALID = "2020-01-01T00:00:00Z";

    private List<Number> listedIds(String status) throws Exception {
        var body = getAuthorized(CLIENTS, "q", scope, "status", status)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.content[*].id");
    }

    @Test
    void rejectsRequestsWithoutToken_CA3() throws Exception {
        var id = insertClient(scope, "SinToken");
        var body = versionBody(versionOf(id));

        postWithoutToken(deactivatePath(id), body).andExpect(status().isUnauthorized());
        postWithoutToken(reactivatePath(id), body).andExpect(status().isUnauthorized());
    }

    @Test
    void missingBlankOrMalformedVersionIs400_CA7() throws Exception {
        var id = insertClient(scope, "Version");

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
    void malformedVersionIsRejectedEvenWhenAlreadyInTargetState_CA7() throws Exception {
        var id = insertClient(scope, "Idempotente");

        postAuthorized(reactivatePath(id), "{\"version\":\"abc\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("version"));
    }

    @Test
    void deactivateHidesFromDefaultListButKeepsPets_CA16() throws Exception {
        var id = insertClient(scope, "Desactivar");
        var pet = insertPet(id, "Mascota" + scope);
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
        assertThat(listedIds("ACTIVE")).extracting(Number::longValue).doesNotContain(id);
        assertThat(listedIds("INACTIVE")).extracting(Number::longValue).containsExactly(id);

        var pets = getAuthorized(ApiPaths.PETS, "clientId", String.valueOf(id))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        List<Number> petIds = JsonPath.read(pets, "$.content[*].id");
        assertThat(petIds).extracting(Number::longValue).containsExactly(pet);
    }

    @Test
    void reactivateReturnsTheClientToTheDefaultList_CA17() throws Exception {
        var id = insertClient(scope, "Reactivar", "3" + uniqueDigits(9), null, null, null, false);
        var before = versionOf(id);

        postAuthorized(reactivatePath(id), versionBody(before))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.version").value(org.hamcrest.Matchers.not(before)));

        assertThat(listedIds("ACTIVE")).extracting(Number::longValue).containsExactly(id);
    }

    @Test
    void actionsAreIdempotentAndSkipVersionValidation_CA18() throws Exception {
        var inactive = insertClient(scope, "Inactivo", "3" + uniqueDigits(9), null, null, null, false);
        var active = insertClient(scope, "Activo");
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
    void doubleDeactivationWithTheSameVersionAnswers200Twice_CA18() throws Exception {
        var id = insertClient(scope, "DobleToque");
        var body = versionBody(versionOf(id));

        postAuthorized(deactivatePath(id), body).andExpect(status().isOk());
        postAuthorized(deactivatePath(id), body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void staleVersionOnARealTransitionIs409AndUnknownIdIs404_CA19() throws Exception {
        var active = insertClient(scope, "Activo");
        var inactive = insertClient(scope, "Inactivo", "3" + uniqueDigits(9), null, null, null, false);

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
                    .andExpect(jsonPath("$.code").value("CLIENT_NOT_FOUND"))
                    .andExpect(jsonPath("$.traceId").isNotEmpty());
        }
    }

    @Test
    void nonNumericIdIs400_CA7() throws Exception {
        postAuthorized(CLIENTS + "/abc/deactivate", versionBody(STALE_BUT_VALID))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("id"));
    }
}
