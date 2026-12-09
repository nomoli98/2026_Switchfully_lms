package com.application.lms.codelab.controller;

import com.application.lms.codelab.domain.Codelab;
import com.application.lms.codelab.repository.CodelabRepository;
import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.subModule.domain.SubModule;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CodelabControllerIntegrationTest {

    private static final String CODELABS_OF_SUB_MODULE_URL = "/codelabs/submodules/{subModuleId}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private CodelabRepository codelabRepository;

    // ---------- GET /codelabs/submodules/{subModuleId} ----------

    @Test
    void getAllCodelabsBySubModule_asCoach_returnsCodelabsInPositionOrder() throws Exception {
        SubModule variables = persistSubModule("Variables");
        Codelab fizzBuzz = persistCodelab("FizzBuzz", variables, 2L);
        Codelab helloWorld = persistCodelab("Hello world", variables, 1L);
        flushAndClear();

        mockMvc.perform(get(CODELABS_OF_SUB_MODULE_URL, variables.getId()).with(token("coach")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].name", contains("Hello world", "FizzBuzz")))
                .andExpect(jsonPath("$[0].id").value(helloWorld.getId().intValue()))
                .andExpect(jsonPath("$[0].position").value(1))
                .andExpect(jsonPath("$[1].id").value(fizzBuzz.getId().intValue()))
                .andExpect(jsonPath("$[1].position").value(2));
    }

    @Test
    void getAllCodelabsBySubModule_asStudent_returnsCodelabs() throws Exception {
        SubModule variables = persistSubModule("Variables");
        persistCodelab("Hello world", variables, 1L);
        flushAndClear();

        mockMvc.perform(get(CODELABS_OF_SUB_MODULE_URL, variables.getId()).with(token("student")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Hello world"));
    }

    @Test
    void getAllCodelabsBySubModule_doesNotReturnCodelabsOfOtherSubModules() throws Exception {
        SubModule variables = persistSubModule("Variables");
        SubModule loops = persistSubModule("Loops");
        persistCodelab("Hello world", variables, 1L);
        persistCodelab("While loop", loops, 1L);
        persistCodelab("Unassigned", null, null);
        flushAndClear();

        mockMvc.perform(get(CODELABS_OF_SUB_MODULE_URL, variables.getId()).with(token("coach")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains("Hello world")));
    }

    @Test
    void getAllCodelabsBySubModule_subModuleWithoutCodelabs_returnsEmptyArray() throws Exception {
        SubModule empty = persistSubModule("Empty");
        flushAndClear();

        mockMvc.perform(get(CODELABS_OF_SUB_MODULE_URL, empty.getId()).with(token("coach")))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void getAllCodelabsBySubModule_unknownSubModule_returnsEmptyArray() throws Exception {
        mockMvc.perform(get(CODELABS_OF_SUB_MODULE_URL, 999_999L).with(token("coach")))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void getAllCodelabsBySubModule_nonNumericId_returns400() throws Exception {
        mockMvc.perform(get(CODELABS_OF_SUB_MODULE_URL, "abc").with(token("coach")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getAllCodelabsBySubModule_withUnrelatedRole_returns403() throws Exception {
        mockMvc.perform(get(CODELABS_OF_SUB_MODULE_URL, 1L).with(token("admin")))
                .andExpect(status().isForbidden());
    }

    @Test
    void getAllCodelabsBySubModule_withoutToken_returns401() throws Exception {
        mockMvc.perform(get(CODELABS_OF_SUB_MODULE_URL, 1L))
                .andExpect(status().isUnauthorized());
    }

    // ---------- POST /codelabs ----------

    @Test
    void createCodelab_asCoach_returns201AndStoresCodelabInTheSubModule() throws Exception {
        SubModule variables = persistSubModule("Variables");
        flushAndClear();

        mockMvc.perform(post("/codelabs").with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("Hello world", variables.getId())))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Hello world"))
                .andExpect(jsonPath("$.position").value(1));

        flushAndClear();
        assertThat(codelabRepository.findAllBySubModule_IdOrderByPosition(variables.getId()))
                .singleElement()
                .satisfies(stored -> {
                    assertThat(stored.getName()).isEqualTo("Hello world");
                    assertThat(stored.getPosition()).isEqualTo(1L);
                });
    }

    @Test
    void createCodelab_isAddedAfterTheExistingCodelabsOfTheSubModule() throws Exception {
        SubModule variables = persistSubModule("Variables");
        persistCodelab("Hello world", variables, 1L);
        persistCodelab("FizzBuzz", variables, 2L);
        flushAndClear();

        mockMvc.perform(post("/codelabs").with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("Swap", variables.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.position").value(3));
    }

    @Test
    void createCodelab_positionOnlyCountsCodelabsOfTheSameSubModule() throws Exception {
        SubModule variables = persistSubModule("Variables");
        SubModule loops = persistSubModule("Loops");
        persistCodelab("While loop", loops, 1L);
        persistCodelab("For loop", loops, 2L);
        flushAndClear();

        mockMvc.perform(post("/codelabs").with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("Hello world", variables.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.position").value(1));
    }

    @Test
    void createCodelab_zeroSubModuleId_returns201AndStoresCodelabWithoutSubModule() throws Exception {
        mockMvc.perform(post("/codelabs").with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("Hello world", 0L)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Hello world"))
                .andExpect(jsonPath("$.position").value(nullValue()));

        flushAndClear();
        assertThat(codelabRepository.findAll())
                .singleElement()
                .satisfies(stored -> {
                    assertThat(stored.getSubModule()).isNull();
                    assertThat(stored.getPosition()).isNull();
                });
    }

    @Test
    void createCodelab_unknownSubModule_returns404AndStoresNothing() throws Exception {
        mockMvc.perform(post("/codelabs").with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("Hello world", 999_999L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No submodule was found for id: 999999"));

        assertThat(codelabRepository.count()).isZero();
    }

    @Test
    void createCodelab_asStudent_returns403AndStoresNothing() throws Exception {
        SubModule variables = persistSubModule("Variables");
        flushAndClear();

        mockMvc.perform(post("/codelabs").with(token("student"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("Hello world", variables.getId())))
                .andExpect(status().isForbidden());

        assertThat(codelabRepository.count()).isZero();
    }

    @Test
    void createCodelab_withoutToken_returns401() throws Exception {
        mockMvc.perform(post("/codelabs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("Hello world", 1L)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createCodelab_blankName_returns400AndStoresNothing() throws Exception {
        SubModule variables = persistSubModule("Variables");
        flushAndClear();

        mockMvc.perform(post("/codelabs").with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("   ", variables.getId())))
                .andExpect(status().isBadRequest());

        assertThat(codelabRepository.count()).isZero();
    }

    @Test
    void createCodelab_missingName_returns400() throws Exception {
        mockMvc.perform(post("/codelabs").with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"subModuleId\": 1 }"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createCodelab_nameOf100Characters_isAccepted() throws Exception {
        SubModule variables = persistSubModule("Variables");
        flushAndClear();

        mockMvc.perform(post("/codelabs").with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("a".repeat(100), variables.getId())))
                .andExpect(status().isCreated());
    }

    @Test
    void createCodelab_nameLongerThan100Characters_returns400() throws Exception {
        SubModule variables = persistSubModule("Variables");
        flushAndClear();

        mockMvc.perform(post("/codelabs").with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("a".repeat(101), variables.getId())))
                .andExpect(status().isBadRequest());

        assertThat(codelabRepository.count()).isZero();
    }

    // Fails until CodelabRequestDto.subModuleId gets @NotNull: a null id passes validation
    // and the service throws a NullPointerException, which becomes a 500.
    @Test
    void createCodelab_missingSubModuleId_returns400() throws Exception {
        mockMvc.perform(post("/codelabs").with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"name\": \"Hello world\" }"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createCodelab_negativeSubModuleId_returns400() throws Exception {
        mockMvc.perform(post("/codelabs").with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("Hello world", -1L)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createCodelab_malformedJson_returns400() throws Exception {
        mockMvc.perform(post("/codelabs").with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ name: "))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createCodelab_withNonJsonBody_returns415() throws Exception {
        mockMvc.perform(post("/codelabs").with(token("coach"))
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("Hello world"))
                .andExpect(status().isUnsupportedMediaType());
    }

    // ---------- GET /codelabs/{id} ----------

    @Test
    void getCodelab_asCoach_returnsTheCodelab() throws Exception {
        Codelab helloWorld = persistCodelab("Hello world", persistSubModule("Variables"), 4L);
        flushAndClear();

        mockMvc.perform(get("/codelabs/{id}", helloWorld.getId()).with(token("coach")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(helloWorld.getId().intValue()))
                .andExpect(jsonPath("$.name").value("Hello world"))
                .andExpect(jsonPath("$.position").value(4));
    }

    @Test
    void getCodelab_asStudent_returnsTheCodelab() throws Exception {
        Codelab helloWorld = persistCodelab("Hello world", persistSubModule("Variables"), 1L);
        flushAndClear();

        mockMvc.perform(get("/codelabs/{id}", helloWorld.getId()).with(token("student")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Hello world"));
    }

    @Test
    void getCodelab_withoutSubModule_returnsTheCodelab() throws Exception {
        Codelab unassigned = persistCodelab("Unassigned", null, null);
        flushAndClear();

        mockMvc.perform(get("/codelabs/{id}", unassigned.getId()).with(token("coach")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Unassigned"))
                .andExpect(jsonPath("$.position").value(nullValue()));
    }

    @Test
    void getCodelab_unknownId_returns404() throws Exception {
        mockMvc.perform(get("/codelabs/{id}", 999_999L).with(token("coach")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No codelab was found for id: 999999"));
    }

    @Test
    void getCodelab_nonNumericId_returns400() throws Exception {
        mockMvc.perform(get("/codelabs/{id}", "abc").with(token("coach")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getCodelab_withUnrelatedRole_returns403() throws Exception {
        mockMvc.perform(get("/codelabs/{id}", 1L).with(token("admin")))
                .andExpect(status().isForbidden());
    }

    @Test
    void getCodelab_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/codelabs/{id}", 1L))
                .andExpect(status().isUnauthorized());
    }

    // ---------- PUT /codelabs/{id} ----------

    @Test
    void updateCodelab_asCoach_returns200AndStoresTheNewName() throws Exception {
        Codelab helloWorld = persistCodelab("Hello world", persistSubModule("Variables"), 2L);
        flushAndClear();

        mockMvc.perform(put("/codelabs/{id}", helloWorld.getId()).with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nameBody("Hello Java")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(helloWorld.getId().intValue()))
                .andExpect(jsonPath("$.name").value("Hello Java"))
                .andExpect(jsonPath("$.position").value(2));

        flushAndClear();
        assertThat(codelabRepository.findById(helloWorld.getId()).orElseThrow().getName()).isEqualTo("Hello Java");
    }

    @Test
    void updateCodelab_trimsTheStoredName() throws Exception {
        Codelab helloWorld = persistCodelab("Hello world", persistSubModule("Variables"), 1L);
        flushAndClear();

        mockMvc.perform(put("/codelabs/{id}", helloWorld.getId()).with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nameBody("   Hello Java   ")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Hello Java"));

        flushAndClear();
        assertThat(codelabRepository.findById(helloWorld.getId()).orElseThrow().getName()).isEqualTo("Hello Java");
    }

    @Test
    void updateCodelab_onlyChangesTheTargetedCodelab() throws Exception {
        SubModule variables = persistSubModule("Variables");
        Codelab helloWorld = persistCodelab("Hello world", variables, 1L);
        Codelab fizzBuzz = persistCodelab("FizzBuzz", variables, 2L);
        flushAndClear();

        mockMvc.perform(put("/codelabs/{id}", helloWorld.getId()).with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nameBody("Hello Java")))
                .andExpect(status().isOk());

        flushAndClear();
        assertThat(codelabRepository.findById(fizzBuzz.getId()).orElseThrow().getName()).isEqualTo("FizzBuzz");
    }

    @Test
    void updateCodelab_keepsSubModuleAndPosition() throws Exception {
        SubModule variables = persistSubModule("Variables");
        Codelab helloWorld = persistCodelab("Hello world", variables, 3L);
        flushAndClear();

        mockMvc.perform(put("/codelabs/{id}", helloWorld.getId()).with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nameBody("Hello Java")))
                .andExpect(status().isOk());

        flushAndClear();
        Codelab stored = codelabRepository.findById(helloWorld.getId()).orElseThrow();
        assertThat(stored.getSubModule().getId()).isEqualTo(variables.getId());
        assertThat(stored.getPosition()).isEqualTo(3L);
    }

    @Test
    void updateCodelab_asStudent_returns403AndKeepsTheName() throws Exception {
        Codelab helloWorld = persistCodelab("Hello world", persistSubModule("Variables"), 1L);
        flushAndClear();

        mockMvc.perform(put("/codelabs/{id}", helloWorld.getId()).with(token("student"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nameBody("Hello Java")))
                .andExpect(status().isForbidden());

        flushAndClear();
        assertThat(codelabRepository.findById(helloWorld.getId()).orElseThrow().getName()).isEqualTo("Hello world");
    }

    @Test
    void updateCodelab_withoutToken_returns401() throws Exception {
        mockMvc.perform(put("/codelabs/{id}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nameBody("Hello Java")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void updateCodelab_unknownId_returns404() throws Exception {
        mockMvc.perform(put("/codelabs/{id}", 999_999L).with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nameBody("Hello Java")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No codelab was found for id: 999999"));
    }

    @Test
    void updateCodelab_blankName_returns400AndKeepsTheName() throws Exception {
        Codelab helloWorld = persistCodelab("Hello world", persistSubModule("Variables"), 1L);
        flushAndClear();

        mockMvc.perform(put("/codelabs/{id}", helloWorld.getId()).with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nameBody("   ")))
                .andExpect(status().isBadRequest());

        flushAndClear();
        assertThat(codelabRepository.findById(helloWorld.getId()).orElseThrow().getName()).isEqualTo("Hello world");
    }

    @Test
    void updateCodelab_missingName_returns400() throws Exception {
        Codelab helloWorld = persistCodelab("Hello world", persistSubModule("Variables"), 1L);
        flushAndClear();

        mockMvc.perform(put("/codelabs/{id}", helloWorld.getId()).with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateCodelab_nameOf100Characters_isAccepted() throws Exception {
        Codelab helloWorld = persistCodelab("Hello world", persistSubModule("Variables"), 1L);
        flushAndClear();

        mockMvc.perform(put("/codelabs/{id}", helloWorld.getId()).with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nameBody("a".repeat(100))))
                .andExpect(status().isOk());
    }

    @Test
    void updateCodelab_nameLongerThan100Characters_returns400() throws Exception {
        Codelab helloWorld = persistCodelab("Hello world", persistSubModule("Variables"), 1L);
        flushAndClear();

        mockMvc.perform(put("/codelabs/{id}", helloWorld.getId()).with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nameBody("a".repeat(101))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateCodelab_malformedJson_returns400() throws Exception {
        mockMvc.perform(put("/codelabs/{id}", 1L).with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ name: "))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateCodelab_withNonJsonBody_returns415() throws Exception {
        mockMvc.perform(put("/codelabs/{id}", 1L).with(token("coach"))
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("Hello Java"))
                .andExpect(status().isUnsupportedMediaType());
    }

    // ---------- helpers ----------

    private static String createBody(String name, Long subModuleId) {
        return """
                { "name": "%s", "subModuleId": %d }
                """.formatted(name, subModuleId);
    }

    private static String nameBody(String name) {
        return """
                { "name": "%s" }
                """.formatted(name);
    }

    private RequestPostProcessor token(String role) {
        return jwt().jwt(token -> token.subject("kc-" + role))
                .authorities(new SimpleGrantedAuthority(role));
    }

    private SubModule persistSubModule(String name) {
        LearningModule module = new LearningModule("Basics");
        entityManager.persist(module);
        SubModule subModule = new SubModule(name, module, 1L);
        entityManager.persist(subModule);
        return subModule;
    }

    private Codelab persistCodelab(String name, SubModule subModule, Long position) {
        Codelab codelab = new Codelab(name, subModule, position);
        entityManager.persist(codelab);
        return codelab;
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}