package com.application.lms.course.controller;

import com.application.lms.course.domain.Course;
import com.application.lms.course.repository.CourseRepository;
import com.application.lms.courseModule.domain.CourseModule;
import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.schoolClass.domain.SchoolClass;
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
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CourseControllerIntegrationTest {

    private static final String CREATE_BODY = """
            {
              "name": "Spring Boot"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private CourseRepository courseRepository;

    // ---------- GET /courses/class/{classId} ----------

    @Test
    void getAllCoursesByClass_asCoach_returnsCoursesWithModuleCount() throws Exception {
        Course java = persistCourse("Java");
        Course angular = persistCourse("Angular");
        addModules(java, 3);
        SchoolClass schoolClass = persistClass("Java Fall 2026", Set.of(java, angular));
        flushAndClear();

        mockMvc.perform(get("/courses/class/{id}", schoolClass.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
               .andExpect(jsonPath("$", hasSize(2)))
               .andExpect(jsonPath("$[*].name", containsInAnyOrder("Java", "Angular")))
               .andExpect(jsonPath("$[?(@.name == 'Java')].id").value(java.getId().intValue()))
               .andExpect(jsonPath("$[?(@.name == 'Java')].moduleCount").value(3))
               .andExpect(jsonPath("$[?(@.name == 'Angular')].moduleCount").value(0));
    }

    @Test
    void getAllCoursesByClass_asStudent_returnsCourses() throws Exception {
        SchoolClass schoolClass = persistClass("Java Fall 2026", Set.of(persistCourse("Java")));
        flushAndClear();

        mockMvc.perform(get("/courses/class/{id}", schoolClass.getId()).with(token("student")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[0].name").value("Java"));
    }

    @Test
    void getAllCoursesByClass_doesNotReturnCoursesOfOtherClasses() throws Exception {
        SchoolClass mine = persistClass("Java", Set.of(persistCourse("Java")));
        persistClass(".NET", Set.of(persistCourse("C#")));
        flushAndClear();

        mockMvc.perform(get("/courses/class/{id}", mine.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[*].name", containsInAnyOrder("Java")));
    }

    @Test
    void getAllCoursesByClass_classWithoutCourses_returnsEmptyArray() throws Exception {
        SchoolClass empty = persistClass("Empty", Set.of());
        flushAndClear();

        mockMvc.perform(get("/courses/class/{id}", empty.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(content().json("[]"));
    }

    @Test
    void getAllCoursesByClass_withUnrelatedRole_returns403() throws Exception {
        mockMvc.perform(get("/courses/class/{id}", 1L).with(token("admin")))
               .andExpect(status().isForbidden());
    }

    @Test
    void getAllCoursesByClass_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/courses/class/{id}", 1L))
               .andExpect(status().isUnauthorized());
    }

    // ---------- POST /courses ----------

    @Test
    void createCourse_asCoach_returns201AndStoresCourse() throws Exception {
        mockMvc.perform(post("/courses").with(token("coach"))
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(CREATE_BODY))
               .andExpect(status().isCreated())
               .andExpect(jsonPath("$.id").isNumber())
               .andExpect(jsonPath("$.name").value("Spring Boot"));

        assertThat(courseRepository.findAll()).extracting(Course::getName).containsExactly("Spring Boot");
    }

    @Test
    void createCourse_asStudent_returns403AndStoresNothing() throws Exception {
        mockMvc.perform(post("/courses").with(token("student"))
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(CREATE_BODY))
               .andExpect(status().isForbidden());

        assertThat(courseRepository.count()).isZero();
    }

    @Test
    void createCourse_withoutToken_returns401() throws Exception {
        mockMvc.perform(post("/courses")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(CREATE_BODY))
               .andExpect(status().isUnauthorized());
    }

    @Test
    void createCourse_withNonJsonBody_returns415() throws Exception {
        mockMvc.perform(post("/courses").with(token("coach"))
                                        .contentType(MediaType.TEXT_PLAIN)
                                        .content("Spring Boot"))
               .andExpect(status().isUnsupportedMediaType());
    }

    // ---------- helpers ----------

    private RequestPostProcessor token(String role) {
        return jwt().jwt(token -> token.subject("kc-" + role))
                    .authorities(new SimpleGrantedAuthority(role));
    }

    private Course persistCourse(String name) {
        Course course = new Course(name);
        entityManager.persist(course);
        return course;
    }

    private void addModules(Course course, int count) {
        for (int position = 1; position <= count; position++) {
            LearningModule module = new LearningModule(null, course.getName() + " module " + position);
            entityManager.persist(module);
            entityManager.persist(new CourseModule(null, course, module, position));
        }
    }

    private SchoolClass persistClass(String name, Set<Course> courses) {
        SchoolClass schoolClass = new SchoolClass(name, LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 31),
                                                  new HashSet<>(), new HashSet<>(courses));
        entityManager.persist(schoolClass);
        return schoolClass;
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}