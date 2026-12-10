package com.application.lms.course.controller;

import com.application.lms.course.domain.Course;
import com.application.lms.courseModule.domain.CourseModule;
import com.application.lms.learningModule.domain.LearningModule;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CourseListingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Test
    void getAllCourses_asCoach_returnsEveryCourseByNameWithItsModuleCount() throws Exception {
        Course spring = persistCourse("Spring");
        persistCourse("Angular");
        LearningModule beans = new LearningModule("Beans");
        entityManager.persist(beans);
        entityManager.persist(new CourseModule(spring, beans, 1L));
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get("/courses/all").with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[*].name", contains("Angular", "Spring")))
               .andExpect(jsonPath("$[*].moduleCount", contains(0, 1)));
    }

    @Test
    void getAllCourses_asStudent_returns403() throws Exception {
        mockMvc.perform(get("/courses/all").with(token("student")))
               .andExpect(status().isForbidden());
    }

    private Course persistCourse(String name) {
        Course course = new Course(name);
        entityManager.persist(course);
        return course;
    }

    private RequestPostProcessor token(String role) {
        return jwt().jwt(token -> token.subject("kc-" + role))
                    .authorities(new SimpleGrantedAuthority(role));
    }
}