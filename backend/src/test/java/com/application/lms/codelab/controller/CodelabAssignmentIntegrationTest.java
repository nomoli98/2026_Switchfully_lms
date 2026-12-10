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
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CodelabAssignmentIntegrationTest {

    private static final String AVAILABLE_URL = "/codelabs/available";
    private static final String CODELABS_OF_SUB_MODULE_URL = "/codelabs/submodules/{subModuleId}";
    private static final String ONE_CODELAB_OF_SUB_MODULE_URL = "/codelabs/submodules/{subModuleId}/{codelabId}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private CodelabRepository codelabRepository;

    // ---------- GET /codelabs/available ----------

    @Test
    void getAvailable_asCoach_returnsOnlyUnassignedCodelabsByName() throws Exception {
        SubModule basics = persistSubModule("Basics");
        persistCodelab("Assigned", basics, 1L);
        persistCodelab("Streams", null, null);
        persistCodelab("Lambdas", null, null);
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

    // ---------- POST /codelabs/submodules/{subModuleId} ----------

    @Test
    void assign_asCoach_returns201AndAddsThemAfterTheExistingOnes() throws Exception {
        SubModule basics = persistSubModule("Basics");
        persistCodelab("Hello world", basics, 1L);
        Codelab streams = persistCodelab("Streams", null, null);
        Codelab lambdas = persistCodelab("Lambdas", null, null);
        flushAndClear();

        mockMvc.perform(post(CODELABS_OF_SUB_MODULE_URL, basics.getId()).with(token("coach"))
                                                                        .contentType(MediaType.APPLICATION_JSON)
                                                                        .content(idsBody(streams.getId(), lambdas.getId())))
               .andExpect(status().isCreated())
               .andExpect(jsonPath("$[*].name", contains("Hello world", "Streams", "Lambdas")))
               .andExpect(jsonPath("$[*].position", contains(1, 2, 3)));
    }

    @Test
    void assign_codelabAlreadyInASubModule_returns409AndChangesNothing() throws Exception {
        SubModule basics = persistSubModule("Basics");
        SubModule other = persistSubModule("Other");
        Codelab taken = persistCodelab("Taken", other, 1L);
        Codelab free = persistCodelab("Free", null, null);
        flushAndClear();

        mockMvc.perform(post(CODELABS_OF_SUB_MODULE_URL, basics.getId()).with(token("coach"))
                                                                        .contentType(MediaType.APPLICATION_JSON)
                                                                        .content(idsBody(free.getId(), taken.getId())))
               .andExpect(status().isConflict());

        assertThat(codelabRepository.countBySubModuleId(basics.getId())).isZero();
        assertThat(codelabRepository.findById(free.getId()).orElseThrow().getSubModule()).isNull();
    }

    @Test
    void assign_emptyList_returns400() throws Exception {
        SubModule basics = persistSubModule("Basics");
        flushAndClear();

        mockMvc.perform(post(CODELABS_OF_SUB_MODULE_URL, basics.getId()).with(token("coach"))
                                                                        .contentType(MediaType.APPLICATION_JSON)
                                                                        .content("{ \"codelabIds\": [] }"))
               .andExpect(status().isBadRequest());
    }

    @Test
    void assign_unknownSubModule_returns404() throws Exception {
        Codelab free = persistCodelab("Free", null, null);
        flushAndClear();

        mockMvc.perform(post(CODELABS_OF_SUB_MODULE_URL, 999_999L).with(token("coach"))
                                                                  .contentType(MediaType.APPLICATION_JSON)
                                                                  .content(idsBody(free.getId())))
               .andExpect(status().isNotFound());
    }

    @Test
    void assign_asStudent_returns403() throws Exception {
        SubModule basics = persistSubModule("Basics");
        Codelab free = persistCodelab("Free", null, null);
        flushAndClear();

        mockMvc.perform(post(CODELABS_OF_SUB_MODULE_URL, basics.getId()).with(token("student"))
                                                                        .contentType(MediaType.APPLICATION_JSON)
                                                                        .content(idsBody(free.getId())))
               .andExpect(status().isForbidden());
    }

    // ---------- DELETE /codelabs/submodules/{subModuleId}/{codelabId} ----------

    @Test
    void unassign_asCoach_returns204LeavesItUnassignedAndRenumbersTheRest() throws Exception {
        SubModule basics = persistSubModule("Basics");
        persistCodelab("One", basics, 1L);
        Codelab two = persistCodelab("Two", basics, 2L);
        persistCodelab("Three", basics, 3L);
        flushAndClear();

        mockMvc.perform(delete(ONE_CODELAB_OF_SUB_MODULE_URL, basics.getId(), two.getId()).with(token("coach")))
               .andExpect(status().isNoContent());

        Codelab detached = codelabRepository.findById(two.getId()).orElseThrow();
        assertThat(detached.getSubModule()).isNull();
        assertThat(detached.getPosition()).isNull();
        assertThat(codelabRepository.findAllBySubModule_IdOrderByPosition(basics.getId()))
                .extracting(Codelab::getName, Codelab::getPosition)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("One", 1L),
                        org.assertj.core.groups.Tuple.tuple("Three", 2L));
    }

    @Test
    void unassign_codelabOfAnotherSubModule_returns404() throws Exception {
        SubModule basics = persistSubModule("Basics");
        SubModule other = persistSubModule("Other");
        Codelab elsewhere = persistCodelab("Elsewhere", other, 1L);
        flushAndClear();

        mockMvc.perform(delete(ONE_CODELAB_OF_SUB_MODULE_URL, basics.getId(), elsewhere.getId()).with(token("coach")))
               .andExpect(status().isNotFound());
    }

    @Test
    void unassign_asStudent_returns403() throws Exception {
        SubModule basics = persistSubModule("Basics");
        Codelab one = persistCodelab("One", basics, 1L);
        flushAndClear();

        mockMvc.perform(delete(ONE_CODELAB_OF_SUB_MODULE_URL, basics.getId(), one.getId()).with(token("student")))
               .andExpect(status().isForbidden());
    }

    // ---------- helpers ----------

    private static String idsBody(Long... ids) {
        StringBuilder json = new StringBuilder("{ \"codelabIds\": [");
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

    private SubModule persistSubModule(String name) {
        LearningModule module = new LearningModule("Module of " + name);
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
