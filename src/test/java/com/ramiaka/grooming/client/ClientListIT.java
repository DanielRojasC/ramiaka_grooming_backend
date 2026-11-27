package com.ramiaka.grooming.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.ramiaka.grooming.shared.web.ApiPaths;
import com.ramiaka.grooming.support.DirectoryITSupport;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

class ClientListIT extends DirectoryITSupport {

    private static final String CLIENTS = ApiPaths.CLIENTS;

    private List<Number> idsOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.content[*].id");
    }

    private List<String> lastNamesOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.content[*].lastName");
    }

    private void assertSingleMatch(String q, long expectedId) throws Exception {
        var result = getAuthorized(CLIENTS, "q", q).andExpect(status().isOk());
        assertThat(idsOf(result)).as("q=%s", q).extracting(Number::longValue).containsExactly(expectedId);
    }

    @Test
    void listsWithDefaultPagingAndOrdering_CA1() throws Exception {
        var zeta = insertClient(scope, "zeta");
        var alfaUpper = insertClient(scope, "Alfa");
        var alfaLower = insertClient(scope, "alfa");
        var bravo = insertClient(scope, "Bravo");

        var result = getAuthorized(CLIENTS, "q", scope)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.totalElements").value(4))
                .andExpect(jsonPath("$.page.totalPages").value(1));

        // lastName ignoring case; ties broken by id ascending ("Alfa" was inserted before "alfa").
        assertThat(idsOf(result)).extracting(Number::longValue).containsExactly(alfaUpper, alfaLower, bravo, zeta);
    }

    @Test
    void exposesOnlySummaryFields_CA2() throws Exception {
        var full = insertClient(
                scope, "Completo", "3101112233", "6011112233", "full-" + scope + "@example.com", "Chapinero", true);
        var minimal = insertClient(scope, "Minimo");

        var body = getAuthorized(CLIENTS, "q", scope)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        List<Map<String, Object>> fullRows = JsonPath.read(body, "$.content[?(@.id==" + full + ")]");
        List<Map<String, Object>> minimalRows = JsonPath.read(body, "$.content[?(@.id==" + minimal + ")]");
        assertThat(fullRows).hasSize(1);
        assertThat(fullRows.getFirst())
                .containsOnlyKeys(
                        "id",
                        "firstName",
                        "lastName",
                        "fullName",
                        "primaryPhone",
                        "email",
                        "neighborhood",
                        "city",
                        "active",
                        "version");
        assertThat(minimalRows.getFirst())
                .containsOnlyKeys(
                        "id", "firstName", "lastName", "fullName", "primaryPhone", "city", "active", "version")
                .doesNotContainKeys("documentNumber", "address", "notes", "secondaryPhone", "documentTypeId");
    }

    @Test
    void listedVersionMatchesTheDetailVersion_CA21() throws Exception {
        var id = insertClient(scope, "Versionado");

        var body = getAuthorized(CLIENTS, "q", scope)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        List<String> listedVersions = JsonPath.read(body, "$.content[?(@.id==" + id + ")].version");
        String detail = JsonPath.read(
                getAuthorized(CLIENTS + "/" + id)
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.version");

        assertThat(listedVersions).containsExactly(detail);
    }

    @Test
    void rejectsRequestsWithoutToken_CA3() throws Exception {
        getWithoutToken(CLIENTS).andExpect(status().isUnauthorized());
    }

    @Test
    void searchMatchesNamesPhonesAndEmailCaseInsensitively_CA4() throws Exception {
        var firstName = "Ana" + randomLetters(8);
        var lastName = "Pérez" + randomLetters(8);
        var primary = "310" + uniqueDigits(7);
        var secondary = "601" + uniqueDigits(7);
        var emailToken = randomLetters(10);
        var id = insertClient(
                firstName, lastName, primary, secondary, "contact-" + emailToken + "@example.com", null, true);
        insertClient("Otra", "Persona" + scope);

        assertSingleMatch(firstName.toLowerCase(), id);
        assertSingleMatch(lastName.toLowerCase(), id);
        assertSingleMatch(firstName + " " + lastName, id);
        assertSingleMatch((firstName + " " + lastName).toUpperCase(), id);
        assertSingleMatch(firstName.toUpperCase(), id);
        assertSingleMatch(primary.substring(0, 3) + " " + primary.substring(3), id);
        assertSingleMatch(secondary.substring(0, 3) + "-" + secondary.substring(3), id);
        assertSingleMatch("(" + secondary.substring(0, 3) + ") " + secondary.substring(3), id);
        assertSingleMatch("contact-" + emailToken, id);
        assertSingleMatch(emailToken.toUpperCase(), id);
    }

    @Test
    void searchTreatsWildcardsAsLiteralText_CA5() throws Exception {
        var literal = insertClient("100%" + scope, "Descuento");
        insertClient(scope, "Normal");

        getAuthorized(CLIENTS, "q", "%%")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(0));
        getAuthorized(CLIENTS, "q", "__")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(0));
        assertSingleMatch("100%" + scope, literal);
        getAuthorized(CLIENTS, "q", "100_" + scope)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    void blankSearchMeansNoFilterAndBadLengthIsRejected_CA6() throws Exception {
        getAuthorized(CLIENTS).andExpect(status().isOk());
        getAuthorized(CLIENTS, "q", "").andExpect(status().isOk());
        getAuthorized(CLIENTS, "q", "   ").andExpect(status().isOk());
        getAuthorized(CLIENTS, "q", "x".repeat(100)).andExpect(status().isOk());

        for (var invalid : List.of("a", " a ", "x".repeat(101))) {
            getAuthorized(CLIENTS, "q", invalid)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.traceId").isNotEmpty())
                    .andExpect(jsonPath("$.errors[0].field").value("q"))
                    .andExpect(jsonPath("$.errors[0].code").value("INVALID_LENGTH"));
        }
    }

    @Test
    void statusFiltersByActiveFlagAndDefaultsToActive_CA7() throws Exception {
        var active1 = insertClient(scope, "Uno");
        var active2 = insertClient(scope, "Dos");
        var inactive = insertClient(scope + "x", "Tres", "3" + uniqueDigits(9), null, null, null, false);

        assertThat(idsOf(getAuthorized(CLIENTS, "q", scope)))
                .extracting(Number::longValue)
                .containsExactlyInAnyOrder(active1, active2);
        assertThat(idsOf(getAuthorized(CLIENTS, "q", scope, "status", "ACTIVE")))
                .extracting(Number::longValue)
                .containsExactlyInAnyOrder(active1, active2);
        assertThat(idsOf(getAuthorized(CLIENTS, "q", scope, "status", "INACTIVE")))
                .extracting(Number::longValue)
                .containsExactly(inactive);
        assertThat(idsOf(getAuthorized(CLIENTS, "q", scope, "status", "ALL")))
                .extracting(Number::longValue)
                .containsExactlyInAnyOrder(active1, active2, inactive);

        getAuthorized(CLIENTS, "status", "BOGUS")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.traceId").isNotEmpty())
                .andExpect(jsonPath("$.errors[0].field").value("status"));
    }

    @Test
    void paginatesCapsSizeAndWhitelistsSort_CA8() throws Exception {
        for (var lastName : List.of("echo", "Delta", "charlie", "Bravo", "alfa")) {
            insertClient(scope, lastName);
        }

        getAuthorized(CLIENTS, "q", scope, "size", "2", "page", "1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(2))
                .andExpect(jsonPath("$.page.number").value(1))
                .andExpect(jsonPath("$.page.totalElements").value(5))
                .andExpect(jsonPath("$.page.totalPages").value(3))
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].lastName").value("charlie"))
                .andExpect(jsonPath("$.content[1].lastName").value("Delta"));

        getAuthorized(CLIENTS, "q", scope, "size", "1000")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(100));

        assertThat(lastNamesOf(getAuthorized(CLIENTS, "q", scope, "sort", "lastName,desc")))
                .containsExactly("echo", "Delta", "charlie", "Bravo", "alfa");

        assertThat(lastNamesOf(getAuthorized(CLIENTS, "q", scope, "sort", "documentNumber,asc")))
                .containsExactly("alfa", "Bravo", "charlie", "Delta", "echo");
        getAuthorized(CLIENTS, "q", scope, "sort", "createdAt,desc").andExpect(status().isOk());
    }
}
