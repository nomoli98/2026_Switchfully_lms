package com.application.lms.courseModule.controller;

import com.application.lms.course.domain.Course;
import com.application.lms.courseModule.domain.CourseModule;
import com.application.lms.courseModule.repository.CourseModuleRepository;
import com.application.lms.learningModule.domain.LearningModule;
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
import static org.assertj.core.api.Assertions.tuple;
import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CourseModuleControllerIntegrationTest {

    private static final String MODULES_OF_COURSE_URL = "/courses/{courseId}/modules";
    private static final String ONE_MODULE_OF_COURSE_URL = "/courses/{courseId}/modules/{moduleId}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private CourseModuleRepository courseModuleRepository;

    // ---------- POST /courses/{courseId}/modules ----------

    @Test
    void assignModules_asCoach_returns201AndTheUpdatedListInOrder() throws Exception {
        Course java = persistCourse("Java");
        LearningModule basics = persistModule("Basics");
        LearningModule oop = persistModule("OOP");
        LearningModule streams = persistModule("Streams");
        linkToCourse(java, basics, 1);
        flushAndClear();

        mockMvc.perform(post(MODULES_OF_COURSE_URL, java.getId()).with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(idsBody(streams.getId(), oop.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[*].name", contains("Basics", "Streams", "OOP")))
                .andExpect(jsonPath("$[*].position", contains(1, 2, 3)));
    }

    @Test
    void assignModules_asStudent_returns403AndSavesNothing() throws Exception {
        Course java = persistCourse("Java");
        LearningModule basics = persistModule("Basics");
        flushAndClear();

        mockMvc.perform(post(MODULES_OF_COURSE_URL, java.getId()).with(token("student"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(idsBody(basics.getId())))
                .andExpect(status().isForbidden());

        assertThat(courseModuleRepository.countByCourse_Id(java.getId())).isZero();
    }

    @Test
    void assignModules_withoutToken_returns401() throws Exception {
        mockMvc.perform(post(MODULES_OF_COURSE_URL, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(idsBody(1L)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void assignModules_emptyList_returns400() throws Exception {
        Course java = persistCourse("Java");
        flushAndClear();

        mockMvc.perform(post(MODULES_OF_COURSE_URL, java.getId()).with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                         { "moduleIds": [] }
                                         """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void assignModules_moduleAlreadyInTheCourse_returns409AndSavesNothing() throws Exception {
        Course java = persistCourse("Java");
        LearningModule basics = persistModule("Basics");
        LearningModule oop = persistModule("OOP");
        linkToCourse(java, basics, 1);
        flushAndClear();

        mockMvc.perform(post(MODULES_OF_COURSE_URL, java.getId()).with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(idsBody(oop.getId(), basics.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(
                        "Module " + basics.getId() + " is already assigned to course " + java.getId()));

        assertThat(courseModuleRepository.countByCourse_Id(java.getId())).isEqualTo(1L);
    }

    @Test
    void assignModules_unknownModule_returns404() throws Exception {
        Course java = persistCourse("Java");
        flushAndClear();

        mockMvc.perform(post(MODULES_OF_COURSE_URL, java.getId()).with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(idsBody(999_999L)))
                .andExpect(status().isNotFound());
    }

    @Test
    void assignModules_unknownCourse_returns404() throws Exception {
        LearningModule basics = persistModule("Basics");
        flushAndClear();

        mockMvc.perform(post(MODULES_OF_COURSE_URL, 999_999L).with(token("coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(idsBody(basics.getId())))
                .andExpect(status().isNotFound());
    }

    // ---------- DELETE /courses/{courseId}/modules/{moduleId} ----------

    @Test
    void removeModule_asCoach_returns204AndRenumbersTheRemainingModules() throws Exception {
        Course java = persistCourse("Java");
        LearningModule basics = persistModule("Basics");
        LearningModule oop = persistModule("OOP");
        LearningModule streams = persistModule("Streams");
        linkToCourse(java, basics, 1);
        linkToCourse(java, oop, 2);
        linkToCourse(java, streams, 3);
        flushAndClear();

        mockMvc.perform(delete(ONE_MODULE_OF_COURSE_URL, java.getId(), oop.getId()).with(token("coach")))
                .andExpect(status().isNoContent());
        flushAndClear();

        assertThat(courseModuleRepository.findAllByCourse_IdOrderByPositionAsc(java.getId()))
                .extracting(link -> link.getLearningModule().getName(), CourseModule::getPosition)
                .containsExactly(
                        tuple("Basics", 1L),
                        tuple("Streams", 2L));
    }

    @Test
    void removeModule_keepsTheModuleItself() throws Exception {
        Course java = persistCourse("Java");
        LearningModule basics = persistModule("Basics");
        linkToCourse(java, basics, 1);
        flushAndClear();

        mockMvc.perform(delete(ONE_MODULE_OF_COURSE_URL, java.getId(), basics.getId()).with(token("coach")))
                .andExpect(status().isNoContent());
        flushAndClear();

        assertThat(entityManager.find(LearningModule.class, basics.getId())).isNotNull();
    }

    @Test
    void removeModule_moduleNotInTheCourse_returns404() throws Exception {
        Course java = persistCourse("Java");
        LearningModule basics = persistModule("Basics");
        flushAndClear();

        mockMvc.perform(delete(ONE_MODULE_OF_COURSE_URL, java.getId(), basics.getId()).with(token("coach")))
                .andExpect(status().isNotFound());
    }

    @Test
    void removeModule_asStudent_returns403AndKeepsTheLink() throws Exception {
        Course java = persistCourse("Java");
        LearningModule basics = persistModule("Basics");
        linkToCourse(java, basics, 1);
        flushAndClear();

        mockMvc.perform(delete(ONE_MODULE_OF_COURSE_URL, java.getId(), basics.getId()).with(token("student")))
                .andExpect(status().isForbidden());

        assertThat(courseModuleRepository.countByCourse_Id(java.getId())).isEqualTo(1L);
    }

    // ---------- helpers ----------

    private static String idsBody(Long... ids) {
        StringBuilder json = new StringBuilder("{ \"moduleIds\": [");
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

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}