package com.ramiaka.grooming.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class ClientDetailIT extends ClientEditITSupport {

    @Test
    void returnsFullDetailWithOptionalFieldsOnlyWhenPresent_CA1() throws Exception {
        var full = insertClient(scope, "Completo", "3101112233", "6011112233", "full@example.com", "Chapinero", true);
        var minimal = insertClient(scope, "Minimo");

        getAuthorized(path(full))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(full))
                .andExpect(jsonPath("$.firstName").value(scope))
                .andExpect(jsonPath("$.lastName").value("Completo"))
                .andExpect(jsonPath("$.documentTypeId").value(DOCUMENT_TYPE_CC))
                .andExpect(jsonPath("$.documentNumber").isNotEmpty())
                .andExpect(jsonPath("$.primaryPhone").value("3101112233"))
                .andExpect(jsonPath("$.secondaryPhone").value("6011112233"))
                .andExpect(jsonPath("$.email").value("full@example.com"))
                .andExpect(jsonPath("$.address").value("Calle 1 # 2-3"))
                .andExpect(jsonPath("$.neighborhood").value("Chapinero"))
                .andExpect(jsonPath("$.city").isNotEmpty())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.version").isNotEmpty());

        var minimalDetail = detail(minimal);
        assertThat(minimalDetail)
                .containsKeys(
                        "id",
                        "firstName",
                        "lastName",
                        "documentTypeId",
                        "documentNumber",
                        "primaryPhone",
                        "address",
                        "city",
                        "active",
                        "version")
                .doesNotContainKeys("secondaryPhone", "email", "neighborhood", "notes");
        assertThat(Instant.parse((String) minimalDetail.get("version"))).isNotNull();
    }

    @Test
    void alsoReturnsInactiveClients_CA1() throws Exception {
        var inactive = insertClient(scope, "Inactivo", "3" + uniqueDigits(9), null, null, null, false);

        getAuthorized(path(inactive))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void unknownIdIs404AndNonNumericIdIs400_CA2() throws Exception {
        getAuthorized(path(Long.MAX_VALUE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CLIENT_NOT_FOUND"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());

        getAuthorized(CLIENTS + "/abc")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.traceId").isNotEmpty())
                .andExpect(jsonPath("$.errors[0].field").value("id"));
    }

    @Test
    void rejectsRequestsWithoutToken_CA3() throws Exception {
        var id = insertClient(scope, "SinToken");

        getWithoutToken(path(id)).andExpect(status().isUnauthorized());
    }
}
