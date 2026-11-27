package com.ramiaka.grooming.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class ClientUpdateIT extends ClientEditITSupport {

    @Test
    void rejectsRequestsWithoutToken_CA3() throws Exception {
        var id = insertClient(scope, "SinToken");

        putWithoutToken(path(id), json(editableCopy(id))).andExpect(status().isUnauthorized());
    }

    @Test
    void updatesAndNormalizesInput_CA4() throws Exception {
        var id = insertClient(scope, "Original");
        var before = versionOf(id);
        var body = editableCopy(id);
        body.put("firstName", "  Ana  ");
        body.put("lastName", " Pérez ");
        body.put("primaryPhone", "300 123 4567");
        body.put("secondaryPhone", "601 234 5678");
        body.put("email", "ANA@Example.COM");
        body.put("address", "  Carrera 7 # 8-9 ");
        body.put("city", "   ");
        body.put("neighborhood", " Usaquén ");
        body.put("notes", " Prefiere WhatsApp ");

        var response = putAuthorized(path(id), json(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Ana"))
                .andExpect(jsonPath("$.lastName").value("Pérez"))
                .andExpect(jsonPath("$.primaryPhone").value("3001234567"))
                .andExpect(jsonPath("$.secondaryPhone").value("6012345678"))
                .andExpect(jsonPath("$.email").value("ana@example.com"))
                .andExpect(jsonPath("$.address").value("Carrera 7 # 8-9"))
                .andExpect(jsonPath("$.neighborhood").value("Usaquén"))
                .andExpect(jsonPath("$.city").value("Bogotá"))
                .andExpect(jsonPath("$.notes").value("Prefiere WhatsApp"))
                .andExpect(jsonPath("$.active").value(true))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String returned = JsonPath.read(response, "$.version");
        assertThat(returned).isNotEqualTo(before).isEqualTo(versionOf(id));
    }

    @Test
    void replacesOptionalFieldsAndIgnoresActive_CA5() throws Exception {
        var id = insertClient(scope, "Reemplazo", "3101112233", "6011112233", "old@example.com", "Chapinero", true);
        var body = editableCopy(id);
        body.remove("secondaryPhone");
        body.put("email", null);
        body.put("neighborhood", null);
        body.put("notes", null);
        body.put("active", false);

        putAuthorized(path(id), json(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));

        assertThat(detail(id))
                .doesNotContainKeys("secondaryPhone", "email", "neighborhood", "notes")
                .containsEntry("active", true);
    }

    @Test
    void staleVersionIs409AndNothingIsPersisted_CA6() throws Exception {
        var id = insertClient(scope, "Concurrente");
        var body = editableCopy(id);
        var original = detail(id);
        var first = editableCopy(id);
        first.put("address", "Primera dirección");
        putAuthorized(path(id), json(first)).andExpect(status().isOk());

        body.put("address", "Segunda dirección");
        putAuthorized(path(id), json(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONCURRENT_MODIFICATION"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());

        assertThat(detail(id)).containsEntry("address", "Primera dirección");
        assertThat(original.get("address")).isNotEqualTo("Primera dirección");
    }

    @Test
    void missingBlankOrMalformedVersionIs400_CA7() throws Exception {
        var id = insertClient(scope, "Version");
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
        var id = insertClient(scope, "Validacion");
        var body = editableCopy(id);
        body.put("firstName", " ");
        body.put("lastName", "x".repeat(81));
        body.put("documentTypeId", null);
        body.put("documentNumber", "");
        body.put("primaryPhone", "1".repeat(21));
        body.put("address", "");
        body.put("email", "no-es-correo");
        body.put("neighborhood", "x".repeat(101));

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
                        "firstName",
                        "lastName",
                        "documentTypeId",
                        "documentNumber",
                        "primaryPhone",
                        "address",
                        "email",
                        "neighborhood");
    }

    @Test
    void documentOfAnotherClientIs409ButOwnOrFreeDocumentIsAccepted_CA9() throws Exception {
        var other = insertClient(scope, "Otro");
        var otherDocument = (String) detail(other).get("documentNumber");
        var id = insertClient(scope, "Propio");

        var clash = editableCopy(id);
        clash.put("documentNumber", otherDocument);
        putAuthorized(path(id), json(clash))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CLIENT_DOCUMENT_EXISTS"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());

        putAuthorized(path(id), json(editableCopy(id))).andExpect(status().isOk());

        var free = editableCopy(id);
        free.put("documentNumber", uniqueDigits(14));
        putAuthorized(path(id), json(free)).andExpect(status().isOk());
    }

    @Test
    void sameNameOrPhoneAsAnotherClientIsAccepted_CA10() throws Exception {
        var other = insertClient(scope, "Gemelo", "3" + uniqueDigits(9), null, null, null, true);
        var otherDetail = detail(other);
        var id = insertClient(scope, "Distinto");
        var body = editableCopy(id);
        body.put("lastName", otherDetail.get("lastName"));
        body.put("primaryPhone", otherDetail.get("primaryPhone"));

        putAuthorized(path(id), json(body)).andExpect(status().isOk());
    }

    @Test
    void changingToUnknownOrInactiveDocumentTypeIs422ButKeepingTheCurrentOneIsAccepted_CA11() throws Exception {
        var id = insertClient(scope, "Catalogo");
        var inactiveType = insertDocumentType(false);
        var unknown = editableCopy(id);
        unknown.put("documentTypeId", Long.MAX_VALUE);
        var inactive = editableCopy(id);
        inactive.put("documentTypeId", inactiveType);

        for (var body : List.of(unknown, inactive)) {
            putAuthorized(path(id), json(body))
                    .andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.code").value("CATALOG_ENTRY_NOT_FOUND"))
                    .andExpect(jsonPath("$.traceId").isNotEmpty());
        }

        setClientDocumentType(id, inactiveType);
        var keep = editableCopy(id);
        keep.put("address", "Nueva dirección");
        putAuthorized(path(id), json(keep))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentTypeId").value(inactiveType));

        var activeType = insertDocumentType(true);
        var change = editableCopy(id);
        change.put("documentTypeId", activeType);
        putAuthorized(path(id), json(change))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentTypeId").value(activeType));
    }

    @Test
    void editingAnInactiveClientKeepsItInactive_CA12() throws Exception {
        var id = insertClient(scope, "Inactivo", "3" + uniqueDigits(9), null, null, null, false);
        var body = editableCopy(id);
        body.put("address", "Otra dirección");

        putAuthorized(path(id), json(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.address").value("Otra dirección"));
    }

    @Test
    void updateWithoutRealChangesKeepsTheVersion_CA13() throws Exception {
        var id = insertClient(scope, "SinCambios");
        var before = versionOf(id);

        putAuthorized(path(id), json(editableCopy(id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(before));

        assertThat(versionOf(id)).isEqualTo(before);
    }

    @Test
    void versionStaysStableAcrossCreateGetPutGet_CA14() throws Exception {
        var created = postAuthorizedRegistration();
        var id = ((Number) JsonPath.read(created, "$.id")).longValue();
        trackClient(id);

        var first = versionOf(id);
        assertThat(versionOf(id)).isEqualTo(first);

        var body = editableCopy(id);
        body.put("address", "Cambio uno");
        var afterPut = (String) JsonPath.read(
                putAuthorized(path(id), json(body))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.version");
        assertThat(afterPut).isNotEqualTo(first);
        assertThat(versionOf(id)).isEqualTo(afterPut);
        assertThat(versionOf(id)).isEqualTo(afterPut);

        var again = editableCopy(id);
        again.put("address", "Cambio dos");
        putAuthorized(path(id), json(again)).andExpect(status().isOk());
        Map<String, Object> last = detail(id);
        assertThat(last.get("version")).isNotEqualTo(afterPut);
    }

    private String postAuthorizedRegistration() throws Exception {
        var request =
                """
                {"firstName":"%s","lastName":"Registro","documentTypeId":%d,"documentNumber":"%s",
                 "primaryPhone":"3%s","address":"Calle 1 # 2-3","confirmDuplicate":true,
                 "pets":[{"name":"Rocky","specieId":%d,"breedId":%d,"sexId":2,"sizeId":2,"coatTypeId":1,
                  "birthDate":"2022-05-10","weightKg":8.5,"color":"Negro","vaccinationComplete":true,
                  "dewormingComplete":true,"hasBittenBefore":false,"requiresMuzzle":false}]}
                """.formatted(scope, DOCUMENT_TYPE_CC, uniqueDigits(12), uniqueDigits(9), SPECIE_DOG, BREED_GOLDEN);
        return mockMvc.perform(post(CLIENTS)
                        .header("Authorization", bearerToken())
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }
}
