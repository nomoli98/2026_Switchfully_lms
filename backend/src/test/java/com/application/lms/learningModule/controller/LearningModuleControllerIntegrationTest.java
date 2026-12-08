package com.application.lms.learningModule.controller;

import com.application.lms.course.domain.Course;
import com.application.lms.courseModule.domain.CourseModule;
import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.learningModule.repository.LearningModuleRepository;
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
import static org.hamcrest.Matchers.*;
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
class LearningModuleControllerIntegrationTest {

    private static final String MODULES_OF_COURSE_URL = "/modules/courses/{courseId}";

    private static final String CREATE_BODY = """
            {
              "name": "Basics"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private LearningModuleRepository learningModuleRepository;

    // ---------- GET /modules/courses/{courseId} ----------

    @Test
    void getAllLearningModulesByCourse_asCoach_returnsModulesWithSubModuleCountAndPosition() throws Exception {
        Course java = persistCourse("Java");
        LearningModule basics = persistModule("Basics");
        LearningModule oop = persistModule("OOP");
        linkToCourse(java, basics, 1);
        linkToCourse(java, oop, 2);
        addSubModules(basics, 3);
        flushAndClear();

        mockMvc.perform(get(MODULES_OF_COURSE_URL, java.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
               .andExpect(jsonPath("$", hasSize(2)))
               .andExpect(jsonPath("$[*].name", containsInAnyOrder("Basics", "OOP")))
               .andExpect(jsonPath("$[?(@.name == 'Basics')].id").value(basics.getId().intValue()))
               .andExpect(jsonPath("$[?(@.name == 'Basics')].subModuleCount").value(3))
               .andExpect(jsonPath("$[?(@.name == 'Basics')].position").value(1))
               .andExpect(jsonPath("$[?(@.name == 'OOP')].subModuleCount").value(0))
               .andExpect(jsonPath("$[?(@.name == 'OOP')].position").value(2));
    }

    @Test
    void getAllLearningModulesByCourse_asStudent_returnsModules() throws Exception {
        Course java = persistCourse("Java");
        linkToCourse(java, persistModule("Basics"), 1);
        flushAndClear();

        mockMvc.perform(get(MODULES_OF_COURSE_URL, java.getId()).with(token("student")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[0].name").value("Basics"));
    }

    @Test
    void getAllLearningModulesByCourse_doesNotReturnModulesOfOtherCourses() throws Exception {
        Course java = persistCourse("Java");
        Course angular = persistCourse("Angular");
        linkToCourse(java, persistModule("Basics"), 1);
        linkToCourse(angular, persistModule("Components"), 1);
        flushAndClear();

        mockMvc.perform(get(MODULES_OF_COURSE_URL, java.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[*].name", containsInAnyOrder("Basics")));
    }

    @Test
    void getAllLearningModulesByCourse_moduleSharedByTwoCourses_hasThePositionOfTheRequestedCourse() throws Exception {
        Course java = persistCourse("Java");
        Course angular = persistCourse("Angular");
        LearningModule git = persistModule("Git");
        linkToCourse(java, git, 1);
        linkToCourse(angular, git, 4);
        flushAndClear();

        mockMvc.perform(get(MODULES_OF_COURSE_URL, angular.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$", hasSize(1)))
               .andExpect(jsonPath("$[0].position").value(4));
    }

    @Test
    void getAllLearningModulesByCourse_courseWithoutModules_returnsEmptyArray() throws Exception {
        Course empty = persistCourse("Empty");
        flushAndClear();

        mockMvc.perform(get(MODULES_OF_COURSE_URL, empty.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(content().json("[]"));
    }

    @Test
    void getAllLearningModulesByCourse_unknownCourse_returnsEmptyArray() throws Exception {
        mockMvc.perform(get(MODULES_OF_COURSE_URL, 999_999L).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(content().json("[]"));
    }

    @Test
    void getAllLearningModulesByCourse_withUnrelatedRole_returns403() throws Exception {
        mockMvc.perform(get(MODULES_OF_COURSE_URL, 1L).with(token("admin")))
               .andExpect(status().isForbidden());
    }

    @Test
    void getAllLearningModulesByCourse_withoutToken_returns401() throws Exception {
        mockMvc.perform(get(MODULES_OF_COURSE_URL, 1L))
               .andExpect(status().isUnauthorized());
    }

    @Test
    void getAllLearningModulesByCourse_returnsModulesSortedByPosition() throws Exception {
        Course java = persistCourse("Java");
        LearningModule third = persistModule("Third");
        LearningModule first = persistModule("First");
        LearningModule second = persistModule("Second");
        linkToCourse(java, third, 3);
        linkToCourse(java, first, 1);
        linkToCourse(java, second, 2);
        flushAndClear();

        mockMvc.perform(get(MODULES_OF_COURSE_URL, java.getId()).with(token("coach")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains("First", "Second", "Third")));
    }

    // ---------- GET /modules ----------

    @Test
    void getAllLearningModules_asCoach_returnsEveryModuleSortedByName() throws Exception {
        persistModule("OOP");
        persistModule("Basics");
        flushAndClear();

        mockMvc.perform(get("/modules").with(token("coach")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[*].name", contains("Basics", "OOP")));
    }

    @Test
    void getAllLearningModules_asCoach_returnsEveryModuleWhetherOrNotItIsInACourse() throws Exception {
        Course java = persistCourse("Java");
        LearningModule basics = persistModule("Basics");
        LearningModule oop = persistModule("OOP");
        linkToCourse(java, basics, 1);
        flushAndClear();

        mockMvc.perform(get("/modules").with(token("coach")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].name", containsInAnyOrder("Basics", "OOP")))
                .andExpect(jsonPath("$[?(@.name == 'OOP')].id").value(oop.getId().intValue()));
    }

    @Test
    void getAllLearningModules_noModules_returnsEmptyArray() throws Exception {
        mockMvc.perform(get("/modules").with(token("coach")))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void getAllLearningModules_asStudent_returns403() throws Exception {
        mockMvc.perform(get("/modules").with(token("student")))
                .andExpect(status().isForbidden());
    }

    @Test
    void getAllLearningModules_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/modules"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- POST /modules ----------

    @Test
    void createLearningModule_asCoach_returns201AndStoresModule() throws Exception {
        mockMvc.perform(post("/modules").with(token("coach"))
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(CREATE_BODY))
               .andExpect(status().isCreated())
               .andExpect(jsonPath("$.id").isNumber())
               .andExpect(jsonPath("$.name").value("Basics"));

        assertThat(learningModuleRepository.findAll()).extracting(LearningModule::getName).containsExactly("Basics");
    }

    @Test
    void createLearningModule_asStudent_returns403AndStoresNothing() throws Exception {
        mockMvc.perform(post("/modules").with(token("student"))
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(CREATE_BODY))
               .andExpect(status().isForbidden());

        assertThat(learningModuleRepository.count()).isZero();
    }

    @Test
    void createLearningModule_withoutToken_returns401() throws Exception {
        mockMvc.perform(post("/modules")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(CREATE_BODY))
               .andExpect(status().isUnauthorized());
    }

    @Test
    void createLearningModule_withNonJsonBody_returns415() throws Exception {
        mockMvc.perform(post("/modules").with(token("coach"))
                                        .contentType(MediaType.TEXT_PLAIN)
                                        .content("Basics"))
               .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void createLearningModule_malformedJson_returns400() throws Exception {
        mockMvc.perform(post("/modules").with(token("coach"))
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("{ name: "))
               .andExpect(status().isBadRequest());
    }

    // ---------- GET /modules/{id} ----------

    @Test
    void getLearningModule_asCoach_returnsTheModule() throws Exception {
        LearningModule basics = persistModule("Basics");
        flushAndClear();

        mockMvc.perform(get("/modules/{id}", basics.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
               .andExpect(jsonPath("$.id").value(basics.getId().intValue()))
               .andExpect(jsonPath("$.name").value("Basics"));
    }

    @Test
    void getLearningModule_asStudent_returnsTheModule() throws Exception {
        LearningModule basics = persistModule("Basics");
        flushAndClear();

        mockMvc.perform(get("/modules/{id}", basics.getId()).with(token("student")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.name").value("Basics"));
    }

    @Test
    void getLearningModule_unknownId_returns404() throws Exception {
        mockMvc.perform(get("/modules/{id}", 999_999L).with(token("coach")))
               .andExpect(status().isNotFound())
               .andExpect(jsonPath("$.detail").value("No module was found for id: 999999"));
    }

    @Test
    void getLearningModule_nonNumericId_returns400() throws Exception {
        mockMvc.perform(get("/modules/{id}", "abc").with(token("coach")))
               .andExpect(status().isBadRequest());
    }

    @Test
    void getLearningModule_withUnrelatedRole_returns403() throws Exception {
        mockMvc.perform(get("/modules/{id}", 1L).with(token("admin")))
               .andExpect(status().isForbidden());
    }

    @Test
    void getLearningModule_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/modules/{id}", 1L))
               .andExpect(status().isUnauthorized());
    }

    // ---------- PUT /modules/{id} ----------

    @Test
    void updateLearningModule_asCoach_returns200AndStoresTheNewName() throws Exception {
        LearningModule basics = persistModule("Basics");
        flushAndClear();

        mockMvc.perform(put("/modules/{id}", basics.getId()).with(token("coach"))
                                                            .contentType(MediaType.APPLICATION_JSON)
                                                            .content(nameBody("Advanced")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.id").value(basics.getId().intValue()))
               .andExpect(jsonPath("$.name").value("Advanced"));

        flushAndClear();
        assertThat(learningModuleRepository.findById(basics.getId()).orElseThrow().getName()).isEqualTo("Advanced");
    }

    @Test
    void updateLearningModule_trimsTheStoredName() throws Exception {
        LearningModule basics = persistModule("Basics");
        flushAndClear();

        mockMvc.perform(put("/modules/{id}", basics.getId()).with(token("coach"))
                                                            .contentType(MediaType.APPLICATION_JSON)
                                                            .content(nameBody("   Advanced   ")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.name").value("Advanced"));

        flushAndClear();
        assertThat(learningModuleRepository.findById(basics.getId()).orElseThrow().getName()).isEqualTo("Advanced");
    }

    @Test
    void updateLearningModule_onlyChangesTheTargetedModule() throws Exception {
        LearningModule basics = persistModule("Basics");
        LearningModule oop = persistModule("OOP");
        flushAndClear();

        mockMvc.perform(put("/modules/{id}", basics.getId()).with(token("coach"))
                                                            .contentType(MediaType.APPLICATION_JSON)
                                                            .content(nameBody("Advanced")))
               .andExpect(status().isOk());

        flushAndClear();
        assertThat(learningModuleRepository.findById(oop.getId()).orElseThrow().getName()).isEqualTo("OOP");
    }

    @Test
    void updateLearningModule_asStudent_returns403AndKeepsTheName() throws Exception {
        LearningModule basics = persistModule("Basics");
        flushAndClear();

        mockMvc.perform(put("/modules/{id}", basics.getId()).with(token("student"))
                                                            .contentType(MediaType.APPLICATION_JSON)
                                                            .content(nameBody("Hacked")))
               .andExpect(status().isForbidden());

        flushAndClear();
        assertThat(learningModuleRepository.findById(basics.getId()).orElseThrow().getName()).isEqualTo("Basics");
    }

    @Test
    void updateLearningModule_withoutToken_returns401() throws Exception {
        mockMvc.perform(put("/modules/{id}", 1L)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(nameBody("Advanced")))
               .andExpect(status().isUnauthorized());
    }

    @Test
    void updateLearningModule_unknownId_returns404() throws Exception {
        mockMvc.perform(put("/modules/{id}", 999_999L).with(token("coach"))
                                                      .contentType(MediaType.APPLICATION_JSON)
                                                      .content(nameBody("Advanced")))
               .andExpect(status().isNotFound())
               .andExpect(jsonPath("$.detail").value("No module was found for id: 999999"));
    }

    @Test
    void updateLearningModule_blankName_returns400AndKeepsTheName() throws Exception {
        LearningModule basics = persistModule("Basics");
        flushAndClear();

        mockMvc.perform(put("/modules/{id}", basics.getId()).with(token("coach"))
                                                            .contentType(MediaType.APPLICATION_JSON)
                                                            .content(nameBody("   ")))
               .andExpect(status().isBadRequest());

        flushAndClear();
        assertThat(learningModuleRepository.findById(basics.getId()).orElseThrow().getName()).isEqualTo("Basics");
    }

    @Test
    void updateLearningModule_missingName_returns400() throws Exception {
        LearningModule basics = persistModule("Basics");
        flushAndClear();

        mockMvc.perform(put("/modules/{id}", basics.getId()).with(token("coach"))
                                                            .contentType(MediaType.APPLICATION_JSON)
                                                            .content("{}"))
               .andExpect(status().isBadRequest());
    }

    @Test
    void updateLearningModule_nameOf100Characters_isAccepted() throws Exception {
        LearningModule basics = persistModule("Basics");
        flushAndClear();

        mockMvc.perform(put("/modules/{id}", basics.getId()).with(token("coach"))
                                                            .contentType(MediaType.APPLICATION_JSON)
                                                            .content(nameBody("a".repeat(100))))
               .andExpect(status().isOk());
    }

    @Test
    void updateLearningModule_nameLongerThan100Characters_returns400() throws Exception {
        LearningModule basics = persistModule("Basics");
        flushAndClear();

        mockMvc.perform(put("/modules/{id}", basics.getId()).with(token("coach"))
                                                            .contentType(MediaType.APPLICATION_JSON)
                                                            .content(nameBody("a".repeat(101))))
               .andExpect(status().isBadRequest());
    }

    @Test
    void updateLearningModule_malformedJson_returns400() throws Exception {
        mockMvc.perform(put("/modules/{id}", 1L).with(token("coach"))
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .content("{ name: "))
               .andExpect(status().isBadRequest());
    }

    @Test
    void updateLearningModule_withNonJsonBody_returns415() throws Exception {
        mockMvc.perform(put("/modules/{id}", 1L).with(token("coach"))
                                                .contentType(MediaType.TEXT_PLAIN)
                                                .content("Advanced"))
               .andExpect(status().isUnsupportedMediaType());
    }

    // ---------- helpers ----------

    private static String nameBody(String name) {
        return """
                { "name": "%s" }
                """.formatted(name);
    }

    private RequestPostProcessor token(String role) {
        return jwt().jwt(token -> token.subject("kc-" + role))
                    .authorities(new SimpleGrantedAuthority(role));
    }

    private Course persistCourse(String name) {
        Course course = new Course(name);
        entityManager.persist(course);
        return course;
    }

    private LearningModule persistModule(String name) {
        LearningModule module = new LearningModule(name);
        entityManager.persist(module);
        return module;
    }

    private void linkToCourse(Course course, LearningModule module, long position) {
        entityManager.persist(new CourseModule(course, module, position));
    }

    private void addSubModules(LearningModule module, int count) {
        for (int position = 1; position <= count; position++) {
            entityManager.persist(new SubModule(module.getName() + " sub-module " + position, module, (long) position));
        }
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}