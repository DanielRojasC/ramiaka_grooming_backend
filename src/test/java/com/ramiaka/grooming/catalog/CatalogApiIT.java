package com.ramiaka.grooming.catalog;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.ramiaka.grooming.auth.model.user.User;
import com.ramiaka.grooming.auth.repository.user.UserRepository;
import com.ramiaka.grooming.catalog.repository.documenttype.DocumentTypeRepository;
import com.ramiaka.grooming.shared.web.ApiPaths;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CatalogApiIT {

    private static final long DOCUMENT_TYPE_CC = 1L;
    private static final long SPECIES_DOG = 1L;
    private static final long MISSING_SPECIES_ID = 9_999_999L;
    private static final String PASSWORD = "RamiakaTestPass123!";

    @Autowired
    MockMvc mockMvc;

    @Autowired
    UserRepository users;

    @Autowired
    DocumentTypeRepository documentTypes;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    JdbcClient jdbc;

    private final List<Long> createdUserIds = new ArrayList<>();

    private String accessToken;

    @BeforeEach
    void authenticate() throws Exception {
        var email = "catalog-" + UUID.randomUUID() + "@ramiaka.local";
        createUser("Catalog IT", email, PASSWORD);
        var login = mockMvc.perform(post(ApiPaths.AUTH + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        accessToken = JsonPath.read(login.getResponse().getContentAsString(), "$.accessToken");
    }

    @AfterEach
    void cleanup() {
        for (var id : createdUserIds) {
            jdbc.sql("delete from users.\"user\" where id = ?").param(id).update();
        }
        createdUserIds.clear();
    }

    @Test
    void listsActiveCatalogsWithToken_CA4() throws Exception {
        mockMvc.perform(get(ApiPaths.CATALOGS + "/document-types").header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].code").isString())
                .andExpect(jsonPath("$[0].name").isString())
                .andExpect(jsonPath("$[0].active").value(true));

        mockMvc.perform(get(ApiPaths.CATALOGS + "/species").header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[0].code").isString())
                .andExpect(jsonPath("$[0].active").value(true));

        mockMvc.perform(get(ApiPaths.CATALOGS + "/pet-sizes").header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[0].name").isString())
                .andExpect(jsonPath("$[0].active").value(true));

        mockMvc.perform(get(ApiPaths.CATALOGS + "/coat-types").header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[0].active").value(true));

        mockMvc.perform(get(ApiPaths.CATALOGS + "/sexes").header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[0].active").value(true));
    }

    @Test
    void listsBreedsForSpeciesOne() throws Exception {
        mockMvc.perform(get(ApiPaths.CATALOGS + "/species/{id}/breeds", SPECIES_DOG)
                        .header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].name").isString())
                .andExpect(jsonPath("$[0].specieId").value((int) SPECIES_DOG))
                .andExpect(jsonPath("$[0].active").value(true));
    }

    @Test
    void breedsForMissingSpeciesReturns404() throws Exception {
        mockMvc.perform(get(ApiPaths.CATALOGS + "/species/{id}/breeds", MISSING_SPECIES_ID)
                        .header("Authorization", bearer()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("SPECIES_NOT_FOUND"));
    }

    @Test
    void requestWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get(ApiPaths.CATALOGS + "/document-types")).andExpect(status().isUnauthorized());
        mockMvc.perform(get(ApiPaths.CATALOGS + "/species")).andExpect(status().isUnauthorized());
        mockMvc.perform(get(ApiPaths.CATALOGS + "/species/{id}/breeds", SPECIES_DOG))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get(ApiPaths.CATALOGS + "/pet-sizes")).andExpect(status().isUnauthorized());
        mockMvc.perform(get(ApiPaths.CATALOGS + "/coat-types")).andExpect(status().isUnauthorized());
        mockMvc.perform(get(ApiPaths.CATALOGS + "/sexes")).andExpect(status().isUnauthorized());
    }

    private String bearer() {
        return "Bearer " + accessToken;
    }

    private User createUser(String name, String email, String password) {
        var documentType = documentTypes
                .findById(DOCUMENT_TYPE_CC)
                .orElseThrow(
                        () -> new IllegalStateException("Document type CC (id=1) missing in config.document_type"));
        var doc =
                String.valueOf(Math.abs(UUID.randomUUID().getMostSignificantBits() % 9_000_000_000L) + 1_000_000_000L);
        var saved = users.save(User.create(name, email, passwordEncoder.encode(password), documentType, doc));
        createdUserIds.add(saved.getId());
        return saved;
    }
}
