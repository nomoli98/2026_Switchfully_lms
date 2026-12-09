package com.application.lms.schoolClassCourse.controller;

import com.application.lms.course.domain.Course;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClassCourse.domain.SchoolClassCourse;
import com.application.lms.schoolClassCourse.repository.SchoolClassCourseRepository;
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

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SchoolClassCourseControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private SchoolClassCourseRepository schoolClassCourseRepository;

    // ---------- POST /class/{classId}/courses ----------

    @Test
    void addCoursesToClass_asCoach_linksAllCoursesAfterTheExistingOnes() throws Exception {
        SchoolClass schoolClass = persistClass();
        Course java = persistCourse("Java");
        Course spring = persistCourse("Spring Boot");
        Course angular = persistCourse("Angular");
        entityManager.persist(new SchoolClassCourse(schoolClass, java, 1L));
        flushAndClear();

        mockMvc.perform(post("/class/{classId}/courses", schoolClass.getId()).with(token("coach"))
                                                                             .contentType(MediaType.APPLICATION_JSON)
                                                                             .content(idsBody(spring.getId(), angular.getId())))
               .andExpect(status().isOk());

        assertThat(schoolClassCourseRepository.getAllByClassesId(schoolClass.getId()))
                .extracting(Course::getName)
                .containsExactly("Java", "Spring Boot", "Angular");
    }

    @Test
    void addCoursesToClass_withDuplicateIds_linksTheCourseOnce() throws Exception {
        SchoolClass schoolClass = persistClass();
        Course java = persistCourse("Java");
        flushAndClear();

        mockMvc.perform(post("/class/{classId}/courses", schoolClass.getId()).with(token("coach"))
                                                                             .contentType(MediaType.APPLICATION_JSON)
                                                                             .content(idsBody(java.getId(), java.getId())))
               .andExpect(status().isOk());

        assertThat(schoolClassCourseRepository.countByClasses_Id(schoolClass.getId())).isEqualTo(1L);
    }

    @Test
    void addCoursesToClass_whenOneCourseIsAlreadyLinked_returns409AndLinksNothing() throws Exception {
        SchoolClass schoolClass = persistClass();
        Course java = persistCourse("Java");
        Course spring = persistCourse("Spring Boot");
        entityManager.persist(new SchoolClassCourse(schoolClass, java, 1L));
        flushAndClear();

        mockMvc.perform(post("/class/{classId}/courses", schoolClass.getId()).with(token("coach"))
                                                                             .contentType(MediaType.APPLICATION_JSON)
                                                                             .content(idsBody(spring.getId(), java.getId())))
               .andExpect(status().isConflict());

        assertThat(schoolClassCourseRepository.countByClasses_Id(schoolClass.getId())).isEqualTo(1L);
    }

    @Test
    void addCoursesToClass_withUnknownCourse_returns404AndLinksNothing() throws Exception {
        SchoolClass schoolClass = persistClass();
        Course java = persistCourse("Java");
        flushAndClear();

        mockMvc.perform(post("/class/{classId}/courses", schoolClass.getId()).with(token("coach"))
                                                                             .contentType(MediaType.APPLICATION_JSON)
                                                                             .content(idsBody(java.getId(), 999_999L)))
               .andExpect(status().isNotFound());

        assertThat(schoolClassCourseRepository.countByClasses_Id(schoolClass.getId())).isZero();
    }

    @Test
    void addCoursesToClass_withUnknownClass_returns404() throws Exception {
        Course java = persistCourse("Java");
        flushAndClear();

        mockMvc.perform(post("/class/{classId}/courses", 999_999L).with(token("coach"))
                                                                  .contentType(MediaType.APPLICATION_JSON)
                                                                  .content(idsBody(java.getId())))
               .andExpect(status().isNotFound());
    }

    @Test
    void addCoursesToClass_withEmptyList_returns400() throws Exception {
        SchoolClass schoolClass = persistClass();
        flushAndClear();

        mockMvc.perform(post("/class/{classId}/courses", schoolClass.getId()).with(token("coach"))
                                                                             .contentType(MediaType.APPLICATION_JSON)
                                                                             .content("""
                                                                                     { "courseIds": [] }
                                                                                     """))
               .andExpect(status().isBadRequest());
    }

    @Test
    void addCoursesToClass_asStudent_returns403AndLinksNothing() throws Exception {
        SchoolClass schoolClass = persistClass();
        Course java = persistCourse("Java");
        flushAndClear();

        mockMvc.perform(post("/class/{classId}/courses", schoolClass.getId()).with(token("student"))
                                                                             .contentType(MediaType.APPLICATION_JSON)
                                                                             .content(idsBody(java.getId())))
               .andExpect(status().isForbidden());

        assertThat(schoolClassCourseRepository.countByClasses_Id(schoolClass.getId())).isZero();
    }

    @Test
    void addCoursesToClass_withoutToken_returns401() throws Exception {
        mockMvc.perform(post("/class/{classId}/courses", 1L)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(idsBody(1L)))
               .andExpect(status().isUnauthorized());
    }

    // ---------- helpers ----------

    private static String idsBody(Long... ids) {
        return """
                { "courseIds": [%s] }
                """.formatted(Arrays.stream(ids).map(String::valueOf).collect(Collectors.joining(", ")));
    }

    private RequestPostProcessor token(String role) {
        return jwt().jwt(token -> token.subject("kc-" + role))
                    .authorities(new SimpleGrantedAuthority(role));
    }

    private SchoolClass persistClass() {
        SchoolClass schoolClass = new SchoolClass("Java Fall 2026", LocalDate.of(2026, 9, 1),
                                                  LocalDate.of(2027, 1, 31), Set.of());
        entityManager.persist(schoolClass);
        return schoolClass;
    }

    private Course persistCourse(String name) {
        Course course = new Course(name);
        entityManager.persist(course);
        return course;
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
