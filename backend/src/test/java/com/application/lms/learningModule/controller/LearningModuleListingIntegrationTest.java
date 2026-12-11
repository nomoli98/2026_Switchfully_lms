package com.application.lms.learningModule.controller;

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

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LearningModuleListingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Test
    void getAllLearningModulesAsListing_asCoach_returnsEveryModuleByNameWithItsSubModuleCount() throws Exception {
        LearningModule oop = new LearningModule("OOP");
        LearningModule basics = new LearningModule("Basics");
        entityManager.persist(oop);
        entityManager.persist(basics);
        entityManager.persist(new SubModule("Classes", oop, 1L));
        entityManager.persist(new SubModule("Interfaces", oop, 2L));
        flushAndClear();

        mockMvc.perform(get("/modules/all").with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[*].name", contains("Basics", "OOP")))
               .andExpect(jsonPath("$[*].subModuleCount", contains(0, 2)));
    }

    @Test
    void getAllLearningModulesAsListing_asStudent_returns403() throws Exception {
        mockMvc.perform(get("/modules/all").with(token("student")))
               .andExpect(status().isForbidden());
    }

    @Test
    void getAllLearningModulesAsListing_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/modules/all"))
               .andExpect(status().isUnauthorized());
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