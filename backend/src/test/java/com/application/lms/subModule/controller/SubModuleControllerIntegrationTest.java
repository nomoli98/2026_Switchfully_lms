package com.application.lms.subModule.controller;

import com.application.lms.codelab.domain.Codelab;
import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.subModule.domain.SubModule;
import com.application.lms.subModule.repository.SubModuleRepository;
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
class SubModuleControllerIntegrationTest {

    private static final String SUB_MODULES_OF_MODULE_URL = "/submodules/modules/{moduleId}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private SubModuleRepository subModuleRepository;

    // ---------- GET /submodules/modules/{moduleId} ----------

    @Test
    void getAllSubModulesByLearningModule_asCoach_returnsSubModulesInPositionOrderWithCodelabCount() throws Exception {
        LearningModule basics = persistModule("Basics");
        SubModule loops = persistSubModule("Loops", basics, 2L);
        SubModule variables = persistSubModule("Variables", basics, 1L);
        addCodelabs(variables, 3);
        flushAndClear();

        mockMvc.perform(get(SUB_MODULES_OF_MODULE_URL, basics.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
               .andExpect(jsonPath("$", hasSize(2)))
               .andExpect(jsonPath("$[*].name", contains("Variables", "Loops")))
               .andExpect(jsonPath("$[0].id").value(variables.getId().intValue()))
               .andExpect(jsonPath("$[0].codelabCount").value(3))
               .andExpect(jsonPath("$[0].position").value(1))
               .andExpect(jsonPath("$[1].id").value(loops.getId().intValue()))
               .andExpect(jsonPath("$[1].codelabCount").value(0))
               .andExpect(jsonPath("$[1].position").value(2));
    }

    @Test
    void getAllSubModulesByLearningModule_asStudent_returnsSubModules() throws Exception {
        LearningModule basics = persistModule("Basics");
        persistSubModule("Variables", basics, 1L);
        flushAndClear();

        mockMvc.perform(get(SUB_MODULES_OF_MODULE_URL, basics.getId()).with(token("student")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[0].name").value("Variables"));
    }

    @Test
    void getAllSubModulesByLearningModule_doesNotReturnSubModulesOfOtherModules() throws Exception {
        LearningModule basics = persistModule("Basics");
        LearningModule oop = persistModule("OOP");
        persistSubModule("Variables", basics, 1L);
        persistSubModule("Classes", oop, 1L);
        flushAndClear();

        mockMvc.perform(get(SUB_MODULES_OF_MODULE_URL, basics.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[*].name", contains("Variables")));
    }

    @Test
    void getAllSubModulesByLearningModule_moduleWithoutSubModules_returnsEmptyArray() throws Exception {
        LearningModule empty = persistModule("Empty");
        flushAndClear();

        mockMvc.perform(get(SUB_MODULES_OF_MODULE_URL, empty.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(content().json("[]"));
    }

    @Test
    void getAllSubModulesByLearningModule_unknownModule_returnsEmptyArray() throws Exception {
        mockMvc.perform(get(SUB_MODULES_OF_MODULE_URL, 999_999L).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(content().json("[]"));
    }

    @Test
    void getAllSubModulesByLearningModule_nonNumericId_returns400() throws Exception {
        mockMvc.perform(get(SUB_MODULES_OF_MODULE_URL, "abc").with(token("coach")))
               .andExpect(status().isBadRequest());
    }

    @Test
    void getAllSubModulesByLearningModule_withUnrelatedRole_returns403() throws Exception {
        mockMvc.perform(get(SUB_MODULES_OF_MODULE_URL, 1L).with(token("admin")))
               .andExpect(status().isForbidden());
    }

    @Test
    void getAllSubModulesByLearningModule_withoutToken_returns401() throws Exception {
        mockMvc.perform(get(SUB_MODULES_OF_MODULE_URL, 1L))
               .andExpect(status().isUnauthorized());
    }

    // ---------- POST /submodules ----------

    @Test
    void createSubModule_asCoach_returns201AndStoresSubModuleInTheModule() throws Exception {
        LearningModule basics = persistModule("Basics");
        flushAndClear();

        mockMvc.perform(post("/submodules").with(token("coach"))
                                           .contentType(MediaType.APPLICATION_JSON)
                                           .content(createBody("Variables", basics.getId())))
               .andExpect(status().isCreated())
               .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
               .andExpect(jsonPath("$.id").isNumber())
               .andExpect(jsonPath("$.name").value("Variables"))
               .andExpect(jsonPath("$.position").value(1));

        flushAndClear();
        assertThat(subModuleRepository.findAllByModuleIdOrderByPositionAsc(basics.getId()))
                .singleElement()
                .satisfies(stored -> {
                    assertThat(stored.getName()).isEqualTo("Variables");
                    assertThat(stored.getPosition()).isEqualTo(1L);
                });
    }

    @Test
    void createSubModule_isAddedAfterTheExistingSubModulesOfTheModule() throws Exception {
        LearningModule basics = persistModule("Basics");
        persistSubModule("Variables", basics, 1L);
        persistSubModule("Loops", basics, 2L);
        flushAndClear();

        mockMvc.perform(post("/submodules").with(token("coach"))
                                           .contentType(MediaType.APPLICATION_JSON)
                                           .content(createBody("Methods", basics.getId())))
               .andExpect(status().isCreated())
               .andExpect(jsonPath("$.position").value(3));
    }

    @Test
    void createSubModule_positionOnlyCountsSubModulesOfTheSameModule() throws Exception {
        LearningModule basics = persistModule("Basics");
        LearningModule oop = persistModule("OOP");
        persistSubModule("Classes", oop, 1L);
        persistSubModule("Objects", oop, 2L);
        flushAndClear();

        mockMvc.perform(post("/submodules").with(token("coach"))
                                           .contentType(MediaType.APPLICATION_JSON)
                                           .content(createBody("Variables", basics.getId())))
               .andExpect(status().isCreated())
               .andExpect(jsonPath("$.position").value(1));
    }

    @Test
    void createSubModule_unknownModule_returns404AndStoresNothing() throws Exception {
        mockMvc.perform(post("/submodules").with(token("coach"))
                                           .contentType(MediaType.APPLICATION_JSON)
                                           .content(createBody("Variables", 999_999L)))
               .andExpect(status().isNotFound())
               .andExpect(jsonPath("$.detail").value("No module was found for id: 999999"));

        assertThat(subModuleRepository.count()).isZero();
    }

    @Test
    void createSubModule_asStudent_returns403AndStoresNothing() throws Exception {
        LearningModule basics = persistModule("Basics");
        flushAndClear();

        mockMvc.perform(post("/submodules").with(token("student"))
                                           .contentType(MediaType.APPLICATION_JSON)
                                           .content(createBody("Variables", basics.getId())))
               .andExpect(status().isForbidden());

        assertThat(subModuleRepository.count()).isZero();
    }

    @Test
    void createSubModule_withoutToken_returns401() throws Exception {
        mockMvc.perform(post("/submodules")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createBody("Variables", 1L)))
               .andExpect(status().isUnauthorized());
    }

    @Test
    void createSubModule_blankName_returns400AndStoresNothing() throws Exception {
        LearningModule basics = persistModule("Basics");
        flushAndClear();

        mockMvc.perform(post("/submodules").with(token("coach"))
                                           .contentType(MediaType.APPLICATION_JSON)
                                           .content(createBody("   ", basics.getId())))
               .andExpect(status().isBadRequest());

        assertThat(subModuleRepository.count()).isZero();
    }

    @Test
    void createSubModule_missingName_returns400() throws Exception {
        mockMvc.perform(post("/submodules").with(token("coach"))
                                           .contentType(MediaType.APPLICATION_JSON)
                                           .content("{ \"learningModuleId\": 1 }"))
               .andExpect(status().isBadRequest());
    }

    @Test
    void createSubModule_nameOf100Characters_isAccepted() throws Exception {
        LearningModule basics = persistModule("Basics");
        flushAndClear();

        mockMvc.perform(post("/submodules").with(token("coach"))
                                           .contentType(MediaType.APPLICATION_JSON)
                                           .content(createBody("a".repeat(100), basics.getId())))
               .andExpect(status().isCreated());
    }

    @Test
    void createSubModule_nameLongerThan100Characters_returns400() throws Exception {
        LearningModule basics = persistModule("Basics");
        flushAndClear();

        mockMvc.perform(post("/submodules").with(token("coach"))
                                           .contentType(MediaType.APPLICATION_JSON)
                                           .content(createBody("a".repeat(101), basics.getId())))
               .andExpect(status().isBadRequest());

        assertThat(subModuleRepository.count()).isZero();
    }

    @Test
    void createSubModule_missingModuleId_returns400() throws Exception {
        mockMvc.perform(post("/submodules").with(token("coach"))
                                           .contentType(MediaType.APPLICATION_JSON)
                                           .content("{ \"name\": \"Variables\" }"))
               .andExpect(status().isBadRequest());
    }

    @Test
    void createSubModule_zeroModuleId_returns400() throws Exception {
        mockMvc.perform(post("/submodules").with(token("coach"))
                                           .contentType(MediaType.APPLICATION_JSON)
                                           .content(createBody("Variables", 0L)))
               .andExpect(status().isBadRequest());
    }

    @Test
    void createSubModule_negativeModuleId_returns400() throws Exception {
        mockMvc.perform(post("/submodules").with(token("coach"))
                                           .contentType(MediaType.APPLICATION_JSON)
                                           .content(createBody("Variables", -1L)))
               .andExpect(status().isBadRequest());
    }

    @Test
    void createSubModule_malformedJson_returns400() throws Exception {
        mockMvc.perform(post("/submodules").with(token("coach"))
                                           .contentType(MediaType.APPLICATION_JSON)
                                           .content("{ name: "))
               .andExpect(status().isBadRequest());
    }

    @Test
    void createSubModule_withNonJsonBody_returns415() throws Exception {
        mockMvc.perform(post("/submodules").with(token("coach"))
                                           .contentType(MediaType.TEXT_PLAIN)
                                           .content("Variables"))
               .andExpect(status().isUnsupportedMediaType());
    }

    // ---------- GET /submodules/{id} ----------

    @Test
    void getSubModule_asCoach_returnsTheSubModule() throws Exception {
        LearningModule basics = persistModule("Basics");
        SubModule variables = persistSubModule("Variables", basics, 4L);
        flushAndClear();

        mockMvc.perform(get("/submodules/{id}", variables.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
               .andExpect(jsonPath("$.id").value(variables.getId().intValue()))
               .andExpect(jsonPath("$.name").value("Variables"))
               .andExpect(jsonPath("$.position").value(4));
    }

    @Test
    void getSubModule_asStudent_returnsTheSubModule() throws Exception {
        SubModule variables = persistSubModule("Variables", persistModule("Basics"), 1L);
        flushAndClear();

        mockMvc.perform(get("/submodules/{id}", variables.getId()).with(token("student")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.name").value("Variables"));
    }

    @Test
    void getSubModule_unknownId_returns404() throws Exception {
        mockMvc.perform(get("/submodules/{id}", 999_999L).with(token("coach")))
               .andExpect(status().isNotFound())
               .andExpect(jsonPath("$.detail").value("No submodule was found for id: 999999"));
    }

    @Test
    void getSubModule_nonNumericId_returns400() throws Exception {
        mockMvc.perform(get("/submodules/{id}", "abc").with(token("coach")))
               .andExpect(status().isBadRequest());
    }

    @Test
    void getSubModule_withUnrelatedRole_returns403() throws Exception {
        mockMvc.perform(get("/submodules/{id}", 1L).with(token("admin")))
               .andExpect(status().isForbidden());
    }

    @Test
    void getSubModule_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/submodules/{id}", 1L))
               .andExpect(status().isUnauthorized());
    }

    // ---------- PUT /submodules/{id} ----------

    @Test
    void updateSubModule_asCoach_returns200AndStoresTheNewName() throws Exception {
        SubModule variables = persistSubModule("Variables", persistModule("Basics"), 2L);
        flushAndClear();

        mockMvc.perform(put("/submodules/{id}", variables.getId()).with(token("coach"))
                                                                  .contentType(MediaType.APPLICATION_JSON)
                                                                  .content(nameBody("Constants")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.id").value(variables.getId().intValue()))
               .andExpect(jsonPath("$.name").value("Constants"))
               .andExpect(jsonPath("$.position").value(2));

        flushAndClear();
        assertThat(subModuleRepository.findById(variables.getId()).orElseThrow().getName()).isEqualTo("Constants");
    }

    @Test
    void updateSubModule_trimsTheStoredName() throws Exception {
        SubModule variables = persistSubModule("Variables", persistModule("Basics"), 1L);
        flushAndClear();

        mockMvc.perform(put("/submodules/{id}", variables.getId()).with(token("coach"))
                                                                  .contentType(MediaType.APPLICATION_JSON)
                                                                  .content(nameBody("   Constants   ")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.name").value("Constants"));

        flushAndClear();
        assertThat(subModuleRepository.findById(variables.getId()).orElseThrow().getName()).isEqualTo("Constants");
    }

    @Test
    void updateSubModule_onlyChangesTheTargetedSubModule() throws Exception {
        LearningModule basics = persistModule("Basics");
        SubModule variables = persistSubModule("Variables", basics, 1L);
        SubModule loops = persistSubModule("Loops", basics, 2L);
        flushAndClear();

        mockMvc.perform(put("/submodules/{id}", variables.getId()).with(token("coach"))
                                                                  .contentType(MediaType.APPLICATION_JSON)
                                                                  .content(nameBody("Constants")))
               .andExpect(status().isOk());

        flushAndClear();
        assertThat(subModuleRepository.findById(loops.getId()).orElseThrow().getName()).isEqualTo("Loops");
    }

    @Test
    void updateSubModule_keepsModuleAndPosition() throws Exception {
        LearningModule basics = persistModule("Basics");
        SubModule variables = persistSubModule("Variables", basics, 3L);
        flushAndClear();

        mockMvc.perform(put("/submodules/{id}", variables.getId()).with(token("coach"))
                                                                  .contentType(MediaType.APPLICATION_JSON)
                                                                  .content(nameBody("Constants")))
               .andExpect(status().isOk());

        flushAndClear();
        SubModule stored = subModuleRepository.findById(variables.getId()).orElseThrow();
        assertThat(stored.getModule().getId()).isEqualTo(basics.getId());
        assertThat(stored.getPosition()).isEqualTo(3L);
    }

    @Test
    void updateSubModule_asStudent_returns403AndKeepsTheName() throws Exception {
        SubModule variables = persistSubModule("Variables", persistModule("Basics"), 1L);
        flushAndClear();

        mockMvc.perform(put("/submodules/{id}", variables.getId()).with(token("student"))
                                                                  .contentType(MediaType.APPLICATION_JSON)
                                                                  .content(nameBody("Hacked")))
               .andExpect(status().isForbidden());

        flushAndClear();
        assertThat(subModuleRepository.findById(variables.getId()).orElseThrow().getName()).isEqualTo("Variables");
    }

    @Test
    void updateSubModule_withoutToken_returns401() throws Exception {
        mockMvc.perform(put("/submodules/{id}", 1L)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(nameBody("Constants")))
               .andExpect(status().isUnauthorized());
    }

    @Test
    void updateSubModule_unknownId_returns404() throws Exception {
        mockMvc.perform(put("/submodules/{id}", 999_999L).with(token("coach"))
                                                         .contentType(MediaType.APPLICATION_JSON)
                                                         .content(nameBody("Constants")))
               .andExpect(status().isNotFound())
               .andExpect(jsonPath("$.detail").value("No submodule was found for id: 999999"));
    }

    @Test
    void updateSubModule_blankName_returns400AndKeepsTheName() throws Exception {
        SubModule variables = persistSubModule("Variables", persistModule("Basics"), 1L);
        flushAndClear();

        mockMvc.perform(put("/submodules/{id}", variables.getId()).with(token("coach"))
                                                                  .contentType(MediaType.APPLICATION_JSON)
                                                                  .content(nameBody("   ")))
               .andExpect(status().isBadRequest());

        flushAndClear();
        assertThat(subModuleRepository.findById(variables.getId()).orElseThrow().getName()).isEqualTo("Variables");
    }

    @Test
    void updateSubModule_missingName_returns400() throws Exception {
        SubModule variables = persistSubModule("Variables", persistModule("Basics"), 1L);
        flushAndClear();

        mockMvc.perform(put("/submodules/{id}", variables.getId()).with(token("coach"))
                                                                  .contentType(MediaType.APPLICATION_JSON)
                                                                  .content("{}"))
               .andExpect(status().isBadRequest());
    }

    @Test
    void updateSubModule_nameOf100Characters_isAccepted() throws Exception {
        SubModule variables = persistSubModule("Variables", persistModule("Basics"), 1L);
        flushAndClear();

        mockMvc.perform(put("/submodules/{id}", variables.getId()).with(token("coach"))
                                                                  .contentType(MediaType.APPLICATION_JSON)
                                                                  .content(nameBody("a".repeat(100))))
               .andExpect(status().isOk());
    }

    @Test
    void updateSubModule_nameLongerThan100Characters_returns400() throws Exception {
        SubModule variables = persistSubModule("Variables", persistModule("Basics"), 1L);
        flushAndClear();

        mockMvc.perform(put("/submodules/{id}", variables.getId()).with(token("coach"))
                                                                  .contentType(MediaType.APPLICATION_JSON)
                                                                  .content(nameBody("a".repeat(101))))
               .andExpect(status().isBadRequest());
    }

    @Test
    void updateSubModule_malformedJson_returns400() throws Exception {
        mockMvc.perform(put("/submodules/{id}", 1L).with(token("coach"))
                                                   .contentType(MediaType.APPLICATION_JSON)
                                                   .content("{ name: "))
               .andExpect(status().isBadRequest());
    }

    @Test
    void updateSubModule_withNonJsonBody_returns415() throws Exception {
        mockMvc.perform(put("/submodules/{id}", 1L).with(token("coach"))
                                                   .contentType(MediaType.TEXT_PLAIN)
                                                   .content("Constants"))
               .andExpect(status().isUnsupportedMediaType());
    }

    // ---------- helpers ----------

    private static String createBody(String name, Long learningModuleId) {
        return """
                { "name": "%s", "learningModuleId": %d }
                """.formatted(name, learningModuleId);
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

    private LearningModule persistModule(String name) {
        LearningModule module = new LearningModule(name);
        entityManager.persist(module);
        return module;
    }

    private SubModule persistSubModule(String name, LearningModule module, Long position) {
        SubModule subModule = new SubModule(name, module, position);
        entityManager.persist(subModule);
        return subModule;
    }

    private void addCodelabs(SubModule subModule, int count) {
        for (int position = 1; position <= count; position++) {
            entityManager.persist(new Codelab(subModule.getName() + " codelab " + position, subModule, (long) position));
        }
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}