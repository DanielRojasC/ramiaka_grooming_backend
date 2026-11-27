package com.ramiaka.grooming.registration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.ramiaka.grooming.auth.model.user.User;
import com.ramiaka.grooming.auth.repository.user.UserRepository;
import com.ramiaka.grooming.catalog.repository.documenttype.DocumentTypeRepository;
import com.ramiaka.grooming.client.repository.client.ClientRepository;
import com.ramiaka.grooming.pet.repository.pet.PetRepository;
import com.ramiaka.grooming.shared.web.ApiHeaders;
import com.ramiaka.grooming.shared.web.ApiPaths;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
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
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RegistrationIT {

    private static final long DOCUMENT_TYPE_CC = 1L;
    private static final String PASSWORD = "RamiakaTestPass123!";
    private static final AtomicInteger PHONE_SEQ = new AtomicInteger(1000);

    @Autowired
    MockMvc mockMvc;

    @Autowired
    UserRepository users;

    @Autowired
    DocumentTypeRepository documentTypes;

    @Autowired
    ClientRepository clients;

    @Autowired
    PetRepository pets;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    JdbcClient jdbc;

    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdClientIds = new ArrayList<>();

    private String accessToken;
    private String nameSuffix;

    @BeforeEach
    void authenticate() throws Exception {
        nameSuffix = UUID.randomUUID().toString().substring(0, 8);
        var email = "reg-" + UUID.randomUUID() + "@ramiaka.local";
        createUser("Registration IT", email, PASSWORD);
        var login = mockMvc.perform(post(ApiPaths.AUTH + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        accessToken = JsonPath.read(login.getResponse().getContentAsString(), "$.accessToken");
    }

    @AfterEach
    void cleanup() {
        for (var clientId : createdClientIds) {
            jdbc.sql("delete from business.pet where client_id = ?")
                    .param(clientId)
                    .update();
            jdbc.sql("delete from business.client where id = ?").param(clientId).update();
        }
        createdClientIds.clear();
        for (var id : createdUserIds) {
            jdbc.sql("delete from users.\"user\" where id = ?").param(id).update();
        }
        createdUserIds.clear();
    }

    @Test
    void createsClientWithOneAndManyPets_CA1() throws Exception {
        var doc1 = uniqueDoc();
        var onePet = mockMvc.perform(authorizedPost()
                        .header(ApiHeaders.IDEMPOTENCY_KEY, UUID.randomUUID().toString())
                        .content(clientPayload(
                                doc1, uniquePhone(), "Ana", "Uno" + nameSuffix, false, petJson("Luna", 1, 3))))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.startsWith(ApiPaths.CLIENTS + "/")))
                .andExpect(jsonPath("$.firstName").value("Ana"))
                .andExpect(jsonPath("$.pets.length()").value(1))
                .andExpect(jsonPath("$.pets[0].name").value("Luna"))
                .andExpect(jsonPath("$.active").value(true))
                .andReturn();
        trackClient(onePet);
        assertThat(pets.findByClientId(readLong(onePet, "$.id"))).hasSize(1);

        var doc2 = uniqueDoc();
        var manyPets = mockMvc.perform(authorizedPost()
                        .header(ApiHeaders.IDEMPOTENCY_KEY, UUID.randomUUID().toString())
                        .content(clientPayload(
                                doc2,
                                uniquePhone(),
                                "Luis",
                                "Dos" + nameSuffix,
                                false,
                                petJson("Max", 1, 2) + "," + petJson("Michi", 2, 32))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pets.length()").value(2))
                .andReturn();
        trackClient(manyPets);
        assertThat(pets.findByClientId(readLong(manyPets, "$.id"))).hasSize(2);
    }

    @Test
    void rejectsEmptyPets_CA2() throws Exception {
        mockMvc.perform(authorizedPost()
                        .header(ApiHeaders.IDEMPOTENCY_KEY, UUID.randomUUID().toString())
                        .content("""
                                {
                                  "firstName":"Ana","lastName":"Vacia%s",
                                  "documentTypeId":1,"documentNumber":"%s",
                                  "primaryPhone":"%s","address":"Calle 1",
                                  "confirmDuplicate":false,"pets":[]
                                }
                                """.formatted(nameSuffix, uniqueDoc(), uniquePhone())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void rejectsDuplicateDocument_CA3() throws Exception {
        var doc = uniqueDoc();
        var first = mockMvc.perform(authorizedPost()
                        .header(ApiHeaders.IDEMPOTENCY_KEY, UUID.randomUUID().toString())
                        .content(clientPayload(
                                doc, uniquePhone(), "Doc", "Uno" + nameSuffix, false, petJson("Luna", 1, 3))))
                .andExpect(status().isCreated())
                .andReturn();
        trackClient(first);

        mockMvc.perform(authorizedPost()
                        .header(ApiHeaders.IDEMPOTENCY_KEY, UUID.randomUUID().toString())
                        .content(clientPayload(
                                doc, uniquePhone(), "Doc", "Dos" + nameSuffix, true, petJson("Sol", 1, 3))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CLIENT_DOCUMENT_EXISTS"));
    }

    @Test
    void warnsPossibleDuplicateThenAllowsConfirm_CA4_R17() throws Exception {
        var phone = uniquePhone();
        var first = mockMvc.perform(authorizedPost()
                        .header(ApiHeaders.IDEMPOTENCY_KEY, UUID.randomUUID().toString())
                        .content(clientPayload(
                                uniqueDoc(), phone, "Ana", "Perez" + nameSuffix, false, petJson("Luna", 1, 3))))
                .andExpect(status().isCreated())
                .andReturn();
        trackClient(first);

        mockMvc.perform(authorizedPost()
                        .header(ApiHeaders.IDEMPOTENCY_KEY, UUID.randomUUID().toString())
                        .content(clientPayload(
                                uniqueDoc(), phone, "Otra", "Persona" + nameSuffix, false, petJson("Sol", 1, 3))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("POSSIBLE_DUPLICATE_CLIENT"))
                .andExpect(jsonPath("$.conflicts").isArray());

        var confirmed = mockMvc.perform(authorizedPost()
                        .header(ApiHeaders.IDEMPOTENCY_KEY, UUID.randomUUID().toString())
                        .content(clientPayload(
                                uniqueDoc(), phone, "Otra", "Persona" + nameSuffix, true, petJson("Sol", 1, 3))))
                .andExpect(status().isCreated())
                .andReturn();
        trackClient(confirmed);
    }

    @Test
    void rejectsBreedSpeciesMismatch_CA5() throws Exception {
        mockMvc.perform(authorizedPost()
                        .header(ApiHeaders.IDEMPOTENCY_KEY, UUID.randomUUID().toString())
                        .content(clientPayload(
                                uniqueDoc(),
                                uniquePhone(),
                                "Breed",
                                "Mismatch" + nameSuffix,
                                false,
                                petJson("Luna", 1, 32))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("BREED_SPECIES_MISMATCH"));
    }

    @Test
    void rejectsUnknownSpecie_CA6() throws Exception {
        mockMvc.perform(authorizedPost()
                        .header(ApiHeaders.IDEMPOTENCY_KEY, UUID.randomUUID().toString())
                        .content(clientPayload(uniqueDoc(), uniquePhone(), "Cat", "Missing" + nameSuffix, false, """
                                {"name":"Luna","specieId":999999,"breedId":3,"sexId":2,"sizeId":2,"coatTypeId":1,
                                 "vaccinationComplete":true,"dewormingComplete":true,"hasBittenBefore":false,"requiresMuzzle":false}
                                """)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("CATALOG_ENTRY_NOT_FOUND"));
    }

    @Test
    void replaysSameIdempotencyKeyOnce_CA7_R16() throws Exception {
        var key = UUID.randomUUID().toString();
        var doc = uniqueDoc();
        var payload = clientPayload(doc, uniquePhone(), "Idem", "Potent" + nameSuffix, false, petJson("Luna", 1, 3));

        var first = mockMvc.perform(
                        authorizedPost().header(ApiHeaders.IDEMPOTENCY_KEY, key).content(payload))
                .andExpect(status().isCreated())
                .andReturn();
        trackClient(first);
        var clientId = readLong(first, "$.id");

        var second = mockMvc.perform(
                        authorizedPost().header(ApiHeaders.IDEMPOTENCY_KEY, key).content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(clientId))
                .andReturn();
        assertThat(readLong(second, "$.id")).isEqualTo(clientId);
        assertThat(clients.findAll().stream()
                        .filter(c -> c.getDocumentNumber().equals(doc))
                        .count())
                .isEqualTo(1);
        assertThat(pets.findByClientId(clientId)).hasSize(1);
    }

    @Test
    void rejectsUnauthenticated_CA8() throws Exception {
        mockMvc.perform(post(ApiPaths.CLIENTS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(ApiHeaders.IDEMPOTENCY_KEY, UUID.randomUUID().toString())
                        .content(clientPayload(
                                uniqueDoc(), uniquePhone(), "No", "Auth" + nameSuffix, false, petJson("Luna", 1, 3))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsIdempotencyKeyReusedWithDifferentBody() throws Exception {
        var key = UUID.randomUUID().toString();
        var firstPayload =
                clientPayload(uniqueDoc(), uniquePhone(), "Key", "ReuseA" + nameSuffix, false, petJson("Luna", 1, 3));
        var first = mockMvc.perform(
                        authorizedPost().header(ApiHeaders.IDEMPOTENCY_KEY, key).content(firstPayload))
                .andExpect(status().isCreated())
                .andReturn();
        trackClient(first);

        var secondPayload =
                clientPayload(uniqueDoc(), uniquePhone(), "Key", "ReuseB" + nameSuffix, false, petJson("Milo", 1, 3));
        mockMvc.perform(authorizedPost().header(ApiHeaders.IDEMPOTENCY_KEY, key).content(secondPayload))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder authorizedPost() {
        return post(ApiPaths.CLIENTS)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken);
    }

    private void trackClient(MvcResult result) throws Exception {
        createdClientIds.add(readLong(result, "$.id"));
    }

    private User createUser(String name, String email, String password) {
        var documentType = documentTypes
                .findById(DOCUMENT_TYPE_CC)
                .orElseThrow(() -> new IllegalStateException("Document type CC (id=1) missing"));
        var doc = uniqueDoc();
        var saved = users.save(User.create(name, email, passwordEncoder.encode(password), documentType, doc));
        createdUserIds.add(saved.getId());
        return saved;
    }

    private static String uniqueDoc() {
        return String.valueOf(Math.abs(UUID.randomUUID().getMostSignificantBits() % 9_000_000_000L) + 1_000_000_000L);
    }

    private static String uniquePhone() {
        return "300" + String.format("%07d", PHONE_SEQ.getAndIncrement() % 10_000_000);
    }

    private static String petJson(String name, long specieId, long breedId) {
        return """
                {"name":"%s","specieId":%d,"breedId":%d,"sexId":2,"sizeId":2,"coatTypeId":1,
                 "birthDate":"2022-05-10","weightKg":8.5,"color":"Negro",
                 "vaccinationComplete":true,"dewormingComplete":true,"hasBittenBefore":false,"requiresMuzzle":false}
                """.formatted(name, specieId, breedId);
    }

    private static String clientPayload(
            String documentNumber,
            String phone,
            String firstName,
            String lastName,
            boolean confirmDuplicate,
            String petsJson) {
        return """
                {
                  "firstName":"%s",
                  "lastName":"%s",
                  "documentTypeId":1,
                  "documentNumber":"%s",
                  "primaryPhone":"%s",
                  "email":"it-%s@example.com",
                  "address":"Calle 1 # 2-3",
                  "neighborhood":"Chapinero",
                  "city":"Bogotá",
                  "confirmDuplicate":%s,
                  "pets":[%s]
                }
                """.formatted(firstName, lastName, documentNumber, phone, documentNumber, confirmDuplicate, petsJson);
    }

    private static Long readLong(MvcResult result, String path) throws Exception {
        Number value = JsonPath.read(result.getResponse().getContentAsString(), path);
        return value.longValue();
    }
}
