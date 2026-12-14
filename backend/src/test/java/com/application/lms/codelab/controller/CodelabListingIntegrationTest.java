package com.application.lms.codelab.controller;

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

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CodelabListingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Test
    void getAllCodelabs_asCoach_returnsEveryCodelabSortedByName() throws Exception {
        LearningModule java = new LearningModule("Java");
        entityManager.persist(java);
        SubModule streams = new SubModule("Streams", java, 1L);
        entityManager.persist(streams);
        entityManager.persist(new Codelab("Map and filter", streams, 1L));
        entityManager.persist(new Codelab("Collectors", streams, 2L));
        flushAndClear();

        mockMvc.perform(get("/codelabs/all").with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[*].name", contains("Collectors", "Map and filter")));
    }

    @Test
    void getAllCodelabs_asStudent_returns403() throws Exception {
        mockMvc.perform(get("/codelabs/all").with(token("student")))
               .andExpect(status().isForbidden());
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