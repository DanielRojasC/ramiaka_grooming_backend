package com.ramiaka.grooming.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.ramiaka.grooming.auth.model.user.User;
import com.ramiaka.grooming.auth.repository.user.UserRepository;
import com.ramiaka.grooming.catalog.repository.documenttype.DocumentTypeRepository;
import com.ramiaka.grooming.shared.web.ApiPaths;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Shared plumbing for the directory (list/search) ITs. They run against the local {@code ramiaka_db} (ADR 0001), which
 * also holds real rows, so every test creates its own data under a random {@link #scope} (letters only) and narrows
 * its queries with it. Data is inserted with JDBC to control {@code active} and nullable columns, and deleted afterwards.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class DirectoryITSupport {

    protected static final long DOCUMENT_TYPE_CC = 1L;
    protected static final long SPECIE_DOG = 1L;
    protected static final long SPECIE_CAT = 2L;
    protected static final long BREED_GOLDEN = 3L;
    protected static final long BREED_CAT_PERSA = 32L;
    protected static final long SEX_FEMALE = 2L;
    protected static final long SIZE_MEDIUM = 2L;
    protected static final long COAT_SHORT = 1L;
    private static final String PASSWORD = "RamiakaTestPass123!";
    private static final Random RANDOM = new Random();

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JdbcClient jdbc;

    @Autowired
    private UserRepository users;

    @Autowired
    private DocumentTypeRepository documentTypes;

    @Autowired
    private PasswordEncoder passwordEncoder;

    /** Random lowercase letters unique to the running test; embed it in names to scope queries to the test's data. */
    protected String scope;

    private String accessToken;
    private final List<Long> userIds = new ArrayList<>();
    private final List<Long> clientIds = new ArrayList<>();
    private final List<Long> petIds = new ArrayList<>();
    private final List<Long> documentTypeIds = new ArrayList<>();
    private final List<Long> breedIds = new ArrayList<>();
    private final List<Long> sexIds = new ArrayList<>();
    private final List<Long> sizeIds = new ArrayList<>();
    private final List<Long> coatTypeIds = new ArrayList<>();

    @BeforeEach
    void authenticate() throws Exception {
        scope = randomLetters(10);
        var email = "dir-" + UUID.randomUUID() + "@ramiaka.local";
        var documentType = documentTypes.findById(DOCUMENT_TYPE_CC).orElseThrow();
        var user = users.save(
                User.create("Directory IT", email, passwordEncoder.encode(PASSWORD), documentType, uniqueDigits(10)));
        userIds.add(user.getId());
        var login = mockMvc.perform(post(ApiPaths.AUTH + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        accessToken = JsonPath.read(login.getResponse().getContentAsString(), "$.accessToken");
    }

    @AfterEach
    void cleanUpData() {
        for (var id : petIds) {
            jdbc.sql("delete from business.pet where id = ?").param(id).update();
        }
        for (var id : clientIds) {
            jdbc.sql("delete from business.pet where client_id = ?").param(id).update();
            jdbc.sql("delete from business.client where id = ?").param(id).update();
        }
        for (var id : breedIds) {
            jdbc.sql("delete from config.breeds where id = ?").param(id).update();
        }
        for (var id : sexIds) {
            jdbc.sql("delete from config.sex where id = ?").param(id).update();
        }
        for (var id : sizeIds) {
            jdbc.sql("delete from config.size where id = ?").param(id).update();
        }
        for (var id : coatTypeIds) {
            jdbc.sql("delete from config.coat_type where id = ?").param(id).update();
        }
        for (var id : documentTypeIds) {
            jdbc.sql("delete from config.document_type where id = ?").param(id).update();
        }
        for (var id : userIds) {
            jdbc.sql("delete from users.\"user\" where id = ?").param(id).update();
        }
        coatTypeIds.clear();
        sizeIds.clear();
        sexIds.clear();
        breedIds.clear();
        documentTypeIds.clear();
        petIds.clear();
        clientIds.clear();
        userIds.clear();
    }

    /** GET with the test user's token; {@code params} are name/value pairs (encoded by MockMvc). */
    protected ResultActions getAuthorized(String path, String... params) throws Exception {
        var request = get(path).header("Authorization", "Bearer " + accessToken);
        for (var i = 0; i < params.length; i += 2) {
            request.param(params[i], params[i + 1]);
        }
        return mockMvc.perform(request);
    }

    protected ResultActions getWithoutToken(String uri) throws Exception {
        return mockMvc.perform(get(uri));
    }

    protected ResultActions putAuthorized(String path, String json) throws Exception {
        return mockMvc.perform(put(path)
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    protected ResultActions postAuthorized(String path, String json) throws Exception {
        return mockMvc.perform(post(path)
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    protected ResultActions putWithoutToken(String path, String json) throws Exception {
        return mockMvc.perform(put(path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected ResultActions postWithoutToken(String path, String json) throws Exception {
        return mockMvc.perform(
                post(path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    /** Bearer token of the test user, for tests that issue requests from other threads. */
    protected String bearerToken() {
        return "Bearer " + accessToken;
    }

    /** Registers a client created through the API so it is deleted (with its pets) after the test. */
    protected void trackClient(long clientId) {
        clientIds.add(clientId);
    }

    /** Temporary {@code config.document_type} row (removed after the test). */
    protected long insertDocumentType(boolean active) {
        var id = jdbc.sql("insert into config.document_type (code, name, active) values (?, ?, ?) returning id")
                .param("T" + randomLetters(10))
                .param("Tipo de prueba " + scope)
                .param(active)
                .query(Long.class)
                .single();
        documentTypeIds.add(id);
        return id;
    }

    protected void setClientDocumentType(long clientId, long documentTypeId) {
        jdbc.sql("update business.client set document_type_id = ? where id = ?")
                .param(documentTypeId)
                .param(clientId)
                .update();
    }

    protected void setClientDocumentNumber(long clientId, String documentNumber) {
        jdbc.sql("update business.client set document_number = ? where id = ?")
                .param(documentNumber)
                .param(clientId)
                .update();
    }

    protected long insertClient(
            String firstName,
            String lastName,
            String primaryPhone,
            @Nullable String secondaryPhone,
            @Nullable String email,
            @Nullable String neighborhood,
            boolean active) {
        var id = jdbc.sql("""
                        insert into business.client
                            (first_name, last_name, document_type_id, document_number, primary_phone,
                             secondary_phone, email, address, neighborhood, active)
                        values (?, ?, ?, ?, ?, ?, ?, 'Calle 1 # 2-3', ?, ?)
                        returning id
                        """)
                .param(firstName)
                .param(lastName)
                .param(DOCUMENT_TYPE_CC)
                .param(uniqueDigits(12))
                .param(primaryPhone)
                .param(secondaryPhone)
                .param(email)
                .param(neighborhood)
                .param(active)
                .query(Long.class)
                .single();
        clientIds.add(id);
        return id;
    }

    /** Active client named {@code <firstName> <lastName>} with a random phone and no optional data. */
    protected long insertClient(String firstName, String lastName) {
        return insertClient(firstName, lastName, "3" + uniqueDigits(9), null, null, null, true);
    }

    protected long insertPet(
            long clientId,
            String name,
            long specieId,
            @Nullable Long breedId,
            boolean active,
            boolean hasBittenBefore,
            boolean requiresMuzzle) {
        var id = jdbc.sql("""
                        insert into business.pet
                            (client_id, name, specie_id, breed_id, active, has_bitten_before, requires_muzzle)
                        values (?, ?, ?, ?, ?, ?, ?)
                        returning id
                        """)
                .param(clientId)
                .param(name)
                .param(specieId)
                .param(breedId)
                .param(active)
                .param(hasBittenBefore)
                .param(requiresMuzzle)
                .query(Long.class)
                .single();
        petIds.add(id);
        return id;
    }

    protected long insertPet(long clientId, String name) {
        return insertPet(clientId, name, SPECIE_DOG, BREED_GOLDEN, true, false, false);
    }

    /** Temporary {@code config.breeds} row (removed after the test). */
    protected long insertBreed(long specieId, boolean active) {
        var id = jdbc.sql("insert into config.breeds (specie_id, name, active) values (?, ?, ?) returning id")
                .param(specieId)
                .param("Raza " + scope + randomLetters(4))
                .param(active)
                .query(Long.class)
                .single();
        breedIds.add(id);
        return id;
    }

    /** Temporary {@code config.sex} row (removed after the test). */
    protected long insertSex(boolean active) {
        var id = jdbc.sql("insert into config.sex (name, active) values (?, ?) returning id")
                .param("X" + randomLetters(12))
                .param(active)
                .query(Long.class)
                .single();
        sexIds.add(id);
        return id;
    }

    /** Temporary {@code config.size} row (removed after the test). */
    protected long insertSize(boolean active) {
        var id = jdbc.sql("insert into config.size (name, active) values (?, ?) returning id")
                .param("Z" + randomLetters(12))
                .param(active)
                .query(Long.class)
                .single();
        sizeIds.add(id);
        return id;
    }

    /** Temporary {@code config.coat_type} row (removed after the test). */
    protected long insertCoatType(boolean active) {
        var id = jdbc.sql("insert into config.coat_type (name, active) values (?, ?) returning id")
                .param("C" + randomLetters(12))
                .param(active)
                .query(Long.class)
                .single();
        coatTypeIds.add(id);
        return id;
    }

    protected void setPetCatalogRefs(
            long petId,
            long specieId,
            @Nullable Long breedId,
            @Nullable Long sexId,
            @Nullable Long sizeId,
            @Nullable Long coatTypeId) {
        jdbc.sql("""
                        update business.pet
                           set specie_id = ?, breed_id = ?, sex_id = ?, size_id = ?, coat_type_id = ?
                         where id = ?
                        """)
                .param(specieId)
                .param(breedId)
                .param(sexId)
                .param(sizeId)
                .param(coatTypeId)
                .param(petId)
                .update();
    }

    protected void setPetOptionalFields(
            long petId,
            @Nullable String color,
            @Nullable String notes,
            boolean vaccinationComplete,
            boolean dewormingComplete) {
        jdbc.sql("""
                        update business.pet
                           set color = ?, notes = ?, vaccination_complete = ?, deworming_complete = ?
                         where id = ?
                        """)
                .param(color)
                .param(notes)
                .param(vaccinationComplete)
                .param(dewormingComplete)
                .param(petId)
                .update();
    }

    protected String catalogName(String table, long id) {
        return jdbc.sql("select name from config." + table + " where id = ?")
                .param(id)
                .query(String.class)
                .single();
    }

    protected static String randomLetters(int length) {
        var letters = new StringBuilder(length);
        for (var i = 0; i < length; i++) {
            letters.append((char) ('a' + RANDOM.nextInt(26)));
        }
        return letters.toString();
    }

    protected static String uniqueDigits(int length) {
        var digits = new StringBuilder(length);
        digits.append(1 + RANDOM.nextInt(9));
        for (var i = 1; i < length; i++) {
            digits.append(RANDOM.nextInt(10));
        }
        return digits.toString();
    }
}
