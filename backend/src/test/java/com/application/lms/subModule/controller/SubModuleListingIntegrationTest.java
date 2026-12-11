package com.application.lms.subModule.controller;

import com.application.lms.codelab.domain.Codelab;
import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.subModule.domain.SubModule;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;

import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.containsInAnyOrder;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SubModuleListingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Test
    void getAllSubModulesAsListing_asCoach_returnsEverySubModuleByNameWithItsCodelabCount() throws Exception {
        persistSubModulesWithCodelabs();

        mockMvc.perform(get("/submodules/all").with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[*].name", contains("Classes", "Streams")))
               .andExpect(jsonPath("$[*].codelabCount", contains(0, 2)));
    }

    @Test
    void getAllSubModules_asCoach_returnsEverySubModule() throws Exception {
        persistSubModulesWithCodelabs();

        mockMvc.perform(get("/submodules").with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[*].name", containsInAnyOrder("Classes", "Streams")));
    }

    @Test
    void getAllSubModulesAsListing_asStudent_returns403() throws Exception {
        mockMvc.perform(get("/submodules/all").with(token("student")))
               .andExpect(status().isForbidden());
    }

    @Test
    void getAllSubModules_asStudent_returns403() throws Exception {
        mockMvc.perform(get("/submodules").with(token("student")))
               .andExpect(status().isForbidden());
    }

    private void persistSubModulesWithCodelabs() {
        LearningModule java = new LearningModule("Java");
        entityManager.persist(java);
        SubModule streams = new SubModule("Streams", java, 1L);
        entityManager.persist(streams);
        entityManager.persist(new SubModule("Classes", java, 2L));
        entityManager.persist(new Codelab("Map and filter", streams, 1L));
        entityManager.persist(new Codelab("Collectors", streams, 2L));
        flushAndClear();
    }

    private RequestPostProcessor token(String role) {
        return jwt().jwt(token -> token.subject("kc-" + role))
                    .authorities(new SimpleGrantedAuthority(role));
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}