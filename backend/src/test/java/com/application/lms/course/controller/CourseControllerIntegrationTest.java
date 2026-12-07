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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

    // ---------- GET /courses/{id} ----------

    @Test
    void getCourse_asCoach_returnsTheCourse() throws Exception {
        Course java = persistCourse("Java");
        flushAndClear();

        mockMvc.perform(get("/courses/{id}", java.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
               .andExpect(jsonPath("$.id").value(java.getId().intValue()))
               .andExpect(jsonPath("$.name").value("Java"));
    }

    @Test
    void getCourse_asStudent_returnsTheCourse() throws Exception {
        Course java = persistCourse("Java");
        flushAndClear();

        mockMvc.perform(get("/courses/{id}", java.getId()).with(token("student")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.name").value("Java"));
    }

    @Test
    void getCourse_unknownId_returns404() throws Exception {
        mockMvc.perform(get("/courses/{id}", 999_999L).with(token("coach")))
               .andExpect(status().isNotFound())
               .andExpect(jsonPath("$.detail").value("No course was found for id: 999999"));
    }

    @Test
    void getCourse_nonNumericId_returns400() throws Exception {
        mockMvc.perform(get("/courses/{id}", "abc").with(token("coach")))
               .andExpect(status().isBadRequest());
    }

    @Test
    void getCourse_withUnrelatedRole_returns403() throws Exception {
        mockMvc.perform(get("/courses/{id}", 1L).with(token("admin")))
               .andExpect(status().isForbidden());
    }

    @Test
    void getCourse_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/courses/{id}", 1L))
               .andExpect(status().isUnauthorized());
    }

    // ---------- PUT /courses/{id} ----------

    @Test
    void updateCourse_asCoach_returns200AndStoresTheNewName() throws Exception {
        Course java = persistCourse("Java");
        flushAndClear();

        mockMvc.perform(put("/courses/{id}", java.getId()).with(token("coach"))
                                                          .contentType(MediaType.APPLICATION_JSON)
                                                          .content(nameBody("Java Advanced")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.id").value(java.getId().intValue()))
               .andExpect(jsonPath("$.name").value("Java Advanced"));

        flushAndClear();
        assertThat(courseRepository.findById(java.getId())).get()
                                                           .extracting(Course::getName)
                                                           .isEqualTo("Java Advanced");
    }

    @Test
    void updateCourse_trimsTheStoredName() throws Exception {
        Course java = persistCourse("Java");
        flushAndClear();

        mockMvc.perform(put("/courses/{id}", java.getId()).with(token("coach"))
                                                          .contentType(MediaType.APPLICATION_JSON)
                                                          .content(nameBody("   Java Advanced   ")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.name").value("Java Advanced"));

        flushAndClear();
        assertThat(courseRepository.findById(java.getId()).orElseThrow().getName()).isEqualTo("Java Advanced");
    }

    @Test
    void updateCourse_onlyChangesTheTargetedCourse() throws Exception {
        Course java = persistCourse("Java");
        Course angular = persistCourse("Angular");
        flushAndClear();

        mockMvc.perform(put("/courses/{id}", java.getId()).with(token("coach"))
                                                          .contentType(MediaType.APPLICATION_JSON)
                                                          .content(nameBody("Java Advanced")))
               .andExpect(status().isOk());

        flushAndClear();
        assertThat(courseRepository.findById(angular.getId()).orElseThrow().getName()).isEqualTo("Angular");
    }

    @Test
    void updateCourse_asStudent_returns403AndKeepsTheName() throws Exception {
        Course java = persistCourse("Java");
        flushAndClear();

        mockMvc.perform(put("/courses/{id}", java.getId()).with(token("student"))
                                                          .contentType(MediaType.APPLICATION_JSON)
                                                          .content(nameBody("Hacked")))
               .andExpect(status().isForbidden());

        flushAndClear();
        assertThat(courseRepository.findById(java.getId()).orElseThrow().getName()).isEqualTo("Java");
    }

    @Test
    void updateCourse_withoutToken_returns401() throws Exception {
        mockMvc.perform(put("/courses/{id}", 1L)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(nameBody("Java Advanced")))
               .andExpect(status().isUnauthorized());
    }

    @Test
    void updateCourse_unknownId_returns404() throws Exception {
        mockMvc.perform(put("/courses/{id}", 999_999L).with(token("coach"))
                                                      .contentType(MediaType.APPLICATION_JSON)
                                                      .content(nameBody("Java Advanced")))
               .andExpect(status().isNotFound());
    }

    @Test
    void updateCourse_blankName_returns400AndKeepsTheName() throws Exception {
        Course java = persistCourse("Java");
        flushAndClear();

        mockMvc.perform(put("/courses/{id}", java.getId()).with(token("coach"))
                                                          .contentType(MediaType.APPLICATION_JSON)
                                                          .content(nameBody("   ")))
               .andExpect(status().isBadRequest());

        flushAndClear();
        assertThat(courseRepository.findById(java.getId()).orElseThrow().getName()).isEqualTo("Java");
    }

    @Test
    void updateCourse_missingName_returns400() throws Exception {
        Course java = persistCourse("Java");
        flushAndClear();

        mockMvc.perform(put("/courses/{id}", java.getId()).with(token("coach"))
                                                          .contentType(MediaType.APPLICATION_JSON)
                                                          .content("{}"))
               .andExpect(status().isBadRequest());
    }

    @Test
    void updateCourse_nameOf100Characters_isAccepted() throws Exception {
        Course java = persistCourse("Java");
        flushAndClear();

        mockMvc.perform(put("/courses/{id}", java.getId()).with(token("coach"))
                                                          .contentType(MediaType.APPLICATION_JSON)
                                                          .content(nameBody("a".repeat(100))))
               .andExpect(status().isOk());
    }

    @Test
    void updateCourse_nameLongerThan100Characters_returns400() throws Exception {
        Course java = persistCourse("Java");
        flushAndClear();

        mockMvc.perform(put("/courses/{id}", java.getId()).with(token("coach"))
                                                          .contentType(MediaType.APPLICATION_JSON)
                                                          .content(nameBody("a".repeat(101))))
               .andExpect(status().isBadRequest());
    }

    @Test
    void updateCourse_malformedJson_returns400() throws Exception {
        mockMvc.perform(put("/courses/{id}", 1L).with(token("coach"))
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .content("{ name: "))
               .andExpect(status().isBadRequest());
    }

    @Test
    void updateCourse_withNonJsonBody_returns415() throws Exception {
        mockMvc.perform(put("/courses/{id}", 1L).with(token("coach"))
                                                .contentType(MediaType.TEXT_PLAIN)
                                                .content("Java Advanced"))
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