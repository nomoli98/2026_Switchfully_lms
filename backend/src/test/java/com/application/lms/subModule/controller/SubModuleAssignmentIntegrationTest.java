package com.application.lms.subModule.controller;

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
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SubModuleAssignmentIntegrationTest {

    private static final String AVAILABLE_URL = "/submodules/available";
    private static final String SUB_MODULES_OF_MODULE_URL = "/submodules/modules/{moduleId}";
    private static final String ONE_SUB_MODULE_OF_MODULE_URL = "/submodules/modules/{moduleId}/{subModuleId}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private SubModuleRepository subModuleRepository;

    // ---------- GET /submodules/available ----------

    @Test
    void getAvailable_asCoach_returnsOnlyUnassignedSubModulesByName() throws Exception {
        LearningModule java = persistModule("Java");
        persistSubModule("Assigned", java, 1L);
        persistSubModule("Streams", null, null);
        persistSubModule("Lambdas", null, null);
        flushAndClear();

        mockMvc.perform(get(AVAILABLE_URL).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[*].name", contains("Lambdas", "Streams")));
    }

    @Test
    void getAvailable_asStudent_returns403() throws Exception {
        mockMvc.perform(get(AVAILABLE_URL).with(token("student")))
               .andExpect(status().isForbidden());
    }

    // ---------- POST /submodules/modules/{moduleId} ----------

    @Test
    void assign_asCoach_returns201AndAddsThemAfterTheExistingOnes() throws Exception {
        LearningModule java = persistModule("Java");
        persistSubModule("Basics", java, 1L);
        SubModule streams = persistSubModule("Streams", null, null);
        SubModule lambdas = persistSubModule("Lambdas", null, null);
        flushAndClear();

        mockMvc.perform(post(SUB_MODULES_OF_MODULE_URL, java.getId()).with(token("coach"))
                                                                     .contentType(MediaType.APPLICATION_JSON)
                                                                     .content(idsBody(streams.getId(), lambdas.getId())))
               .andExpect(status().isCreated())
               .andExpect(jsonPath("$[*].name", contains("Basics", "Streams", "Lambdas")))
               .andExpect(jsonPath("$[*].position", contains(1, 2, 3)));
    }

    @Test
    void assign_subModuleAlreadyInAModule_returns409AndChangesNothing() throws Exception {
        LearningModule java = persistModule("Java");
        LearningModule spring = persistModule("Spring");
        SubModule taken = persistSubModule("Beans", spring, 1L);
        SubModule free = persistSubModule("Streams", null, null);
        flushAndClear();

        mockMvc.perform(post(SUB_MODULES_OF_MODULE_URL, java.getId()).with(token("coach"))
                                                                     .contentType(MediaType.APPLICATION_JSON)
                                                                     .content(idsBody(free.getId(), taken.getId())))
               .andExpect(status().isConflict());

        assertThat(subModuleRepository.countByModule_Id(java.getId())).isZero();
        assertThat(subModuleRepository.findById(free.getId()).orElseThrow().getModule()).isNull();
    }

    @Test
    void assign_emptyList_returns400() throws Exception {
        LearningModule java = persistModule("Java");
        flushAndClear();

        mockMvc.perform(post(SUB_MODULES_OF_MODULE_URL, java.getId()).with(token("coach"))
                                                                     .contentType(MediaType.APPLICATION_JSON)
                                                                     .content("{ \"subModuleIds\": [] }"))
               .andExpect(status().isBadRequest());
    }

    @Test
    void assign_unknownModule_returns404() throws Exception {
        SubModule free = persistSubModule("Streams", null, null);
        flushAndClear();

        mockMvc.perform(post(SUB_MODULES_OF_MODULE_URL, 999_999L).with(token("coach"))
                                                                 .contentType(MediaType.APPLICATION_JSON)
                                                                 .content(idsBody(free.getId())))
               .andExpect(status().isNotFound());
    }

    @Test
    void assign_asStudent_returns403() throws Exception {
        LearningModule java = persistModule("Java");
        SubModule free = persistSubModule("Streams", null, null);
        flushAndClear();

        mockMvc.perform(post(SUB_MODULES_OF_MODULE_URL, java.getId()).with(token("student"))
                                                                     .contentType(MediaType.APPLICATION_JSON)
                                                                     .content(idsBody(free.getId())))
               .andExpect(status().isForbidden());
    }

    // ---------- DELETE /submodules/modules/{moduleId}/{subModuleId} ----------

    @Test
    void unassign_asCoach_returns204LeavesItUnassignedAndRenumbersTheRest() throws Exception {
        LearningModule java = persistModule("Java");
        persistSubModule("Basics", java, 1L);
        SubModule streams = persistSubModule("Streams", java, 2L);
        persistSubModule("Lambdas", java, 3L);
        flushAndClear();

        mockMvc.perform(delete(ONE_SUB_MODULE_OF_MODULE_URL, java.getId(), streams.getId()).with(token("coach")))
               .andExpect(status().isNoContent());

        SubModule detached = subModuleRepository.findById(streams.getId()).orElseThrow();
        assertThat(detached.getModule()).isNull();
        assertThat(detached.getPosition()).isNull();
        assertThat(subModuleRepository.findAllByModuleIdOrderByPositionAsc(java.getId()))
                .extracting(SubModule::getName, SubModule::getPosition)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("Basics", 1L),
                        org.assertj.core.groups.Tuple.tuple("Lambdas", 2L));
    }

    @Test
    void unassign_subModuleOfAnotherModule_returns404() throws Exception {
        LearningModule java = persistModule("Java");
        LearningModule spring = persistModule("Spring");
        SubModule beans = persistSubModule("Beans", spring, 1L);
        flushAndClear();

        mockMvc.perform(delete(ONE_SUB_MODULE_OF_MODULE_URL, java.getId(), beans.getId()).with(token("coach")))
               .andExpect(status().isNotFound());
    }

    @Test
    void unassign_asStudent_returns403() throws Exception {
        LearningModule java = persistModule("Java");
        SubModule basics = persistSubModule("Basics", java, 1L);
        flushAndClear();

        mockMvc.perform(delete(ONE_SUB_MODULE_OF_MODULE_URL, java.getId(), basics.getId()).with(token("student")))
               .andExpect(status().isForbidden());
    }

    // ---------- helpers ----------

    private static String idsBody(Long... ids) {
        StringBuilder json = new StringBuilder("{ \"subModuleIds\": [");
        for (int index = 0; index < ids.length; index++) {
            if (index > 0) {
                json.append(", ");
            }
            json.append(ids[index]);
        }
        return json.append("] }").toString();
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

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
