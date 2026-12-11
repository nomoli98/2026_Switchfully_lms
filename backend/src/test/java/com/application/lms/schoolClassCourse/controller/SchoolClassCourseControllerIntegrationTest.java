package com.application.lms.schoolClassCourse.controller;

import com.application.lms.course.domain.Course;
import com.application.lms.courseModule.domain.CourseModule;
import com.application.lms.learningModule.domain.LearningModule;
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
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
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
                                                                             .content(idsBody(spring.getId(),
                                                                                              angular.getId())))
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
                                                                             .content(idsBody(java.getId(),
                                                                                              java.getId())))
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
                                                                             .content(idsBody(spring.getId(),
                                                                                              java.getId())))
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

    // ---------- GET /class/{classId}/courses ----------

    @Test
    void getAllCoursesByClass_asStudent_returnsTheCoursesInOrderWithTheirModuleCount() throws Exception {
        SchoolClass schoolClass = persistClass();
        Course java = persistCourse("Java");
        Course spring = persistCourse("Spring Boot");
        LearningModule beans = new LearningModule("Beans");
        entityManager.persist(beans);
        entityManager.persist(new CourseModule(spring, beans, 1L));
        entityManager.persist(new SchoolClassCourse(schoolClass, spring, 1L));
        entityManager.persist(new SchoolClassCourse(schoolClass, java, 2L));
        flushAndClear();

        mockMvc.perform(get("/class/{classId}/courses", schoolClass.getId()).with(token("student")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[*].name", contains("Spring Boot", "Java")))
               .andExpect(jsonPath("$[*].moduleCount", contains(1, 0)));
    }

    @Test
    void getAllCoursesByClass_classWithoutCourses_returnsEmptyArray() throws Exception {
        SchoolClass schoolClass = persistClass();
        flushAndClear();

        mockMvc.perform(get("/class/{classId}/courses", schoolClass.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$", hasSize(0)));
    }

    // ---------- POST /class/{classId}/course/{courseId} ----------

    @Test
    void addCourseToClass_asCoach_linksTheCourseAfterTheExistingOnes() throws Exception {
        SchoolClass schoolClass = persistClass();
        Course java = persistCourse("Java");
        Course spring = persistCourse("Spring Boot");
        entityManager.persist(new SchoolClassCourse(schoolClass, java, 1L));
        flushAndClear();

        mockMvc.perform(post("/class/{classId}/course/{courseId}", schoolClass.getId(), spring.getId())
                                .with(token("coach")))
               .andExpect(status().isOk());

        assertThat(schoolClassCourseRepository.getAllByClassesId(schoolClass.getId()))
                .extracting(Course::getName)
                .containsExactly("Java", "Spring Boot");
    }

    @Test
    void addCourseToClass_alreadyLinked_returns409() throws Exception {
        SchoolClass schoolClass = persistClass();
        Course java = persistCourse("Java");
        entityManager.persist(new SchoolClassCourse(schoolClass, java, 1L));
        flushAndClear();

        mockMvc.perform(post("/class/{classId}/course/{courseId}", schoolClass.getId(), java.getId())
                                .with(token("coach")))
               .andExpect(status().isConflict());
    }

    @Test
    void addCourseToClass_unknownCourse_returns404() throws Exception {
        SchoolClass schoolClass = persistClass();
        flushAndClear();

        mockMvc.perform(post("/class/{classId}/course/{courseId}", schoolClass.getId(), 999_999L)
                                .with(token("coach")))
               .andExpect(status().isNotFound());
    }

    @Test
    void addCourseToClass_asStudent_returns403() throws Exception {
        SchoolClass schoolClass = persistClass();
        Course java = persistCourse("Java");
        flushAndClear();

        mockMvc.perform(post("/class/{classId}/course/{courseId}", schoolClass.getId(), java.getId())
                                .with(token("student")))
               .andExpect(status().isForbidden());

        assertThat(schoolClassCourseRepository.countByClasses_Id(schoolClass.getId())).isZero();
    }

    // ---------- DELETE /class/{classId}/course/{courseId} ----------

    @Test
    void removeCourseFromClass_asCoach_unlinksTheCourse() throws Exception {
        SchoolClass schoolClass = persistClass();
        Course java = persistCourse("Java");
        Course spring = persistCourse("Spring Boot");
        entityManager.persist(new SchoolClassCourse(schoolClass, java, 1L));
        entityManager.persist(new SchoolClassCourse(schoolClass, spring, 2L));
        flushAndClear();

        mockMvc.perform(delete("/class/{classId}/course/{courseId}", schoolClass.getId(), java.getId())
                                .with(token("coach")))
               .andExpect(status().isOk());

        assertThat(schoolClassCourseRepository.getAllByClassesId(schoolClass.getId()))
                .extracting(Course::getName)
                .containsExactly("Spring Boot");
    }

    @Test
    void removeCourseFromClass_courseNotLinked_returns409() throws Exception {
        SchoolClass schoolClass = persistClass();
        Course java = persistCourse("Java");
        flushAndClear();

        mockMvc.perform(delete("/class/{classId}/course/{courseId}", schoolClass.getId(), java.getId())
                                .with(token("coach")))
               .andExpect(status().isConflict());
    }

    @Test
    void removeCourseFromClass_unknownClass_returns404() throws Exception {
        Course java = persistCourse("Java");
        flushAndClear();

        mockMvc.perform(delete("/class/{classId}/course/{courseId}", 999_999L, java.getId())
                                .with(token("coach")))
               .andExpect(status().isNotFound());
    }

    @Test
    void removeCourseFromClass_asStudent_returns403AndKeepsTheLink() throws Exception {
        SchoolClass schoolClass = persistClass();
        Course java = persistCourse("Java");
        entityManager.persist(new SchoolClassCourse(schoolClass, java, 1L));
        flushAndClear();

        mockMvc.perform(delete("/class/{classId}/course/{courseId}", schoolClass.getId(), java.getId())
                                .with(token("student")))
               .andExpect(status().isForbidden());

        assertThat(schoolClassCourseRepository.countByClasses_Id(schoolClass.getId())).isEqualTo(1L);
    }

    // ---------- GET /class/{classId}/available-courses ----------

    @Test
    void getCoursesNotLinkedToClass_asCoach_returnsOnlyTheOtherCoursesByName() throws Exception {
        SchoolClass schoolClass = persistClass();
        Course java = persistCourse("Java");
        persistCourse("Spring Boot");
        persistCourse("Angular");
        entityManager.persist(new SchoolClassCourse(schoolClass, java, 1L));
        flushAndClear();

        mockMvc.perform(get("/class/{classId}/available-courses", schoolClass.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[*].name", contains("Angular", "Spring Boot")))
               .andExpect(jsonPath("$[*].moduleCount", contains(0, 0)));
    }

    @Test
    void getCoursesNotLinkedToClass_unknownClass_returns404() throws Exception {
        mockMvc.perform(get("/class/{classId}/available-courses", 999_999L).with(token("coach")))
               .andExpect(status().isNotFound());
    }

    @Test
    void getCoursesNotLinkedToClass_asStudent_returns403() throws Exception {
        SchoolClass schoolClass = persistClass();
        flushAndClear();

        mockMvc.perform(get("/class/{classId}/available-courses", schoolClass.getId()).with(token("student")))
               .andExpect(status().isForbidden());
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