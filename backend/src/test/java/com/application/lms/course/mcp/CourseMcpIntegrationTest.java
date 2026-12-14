package com.application.lms.course.mcp;

import com.application.lms.course.domain.Course;
import com.application.lms.course.repository.CourseRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CourseMcpIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private CourseRepository courseRepository;

    @Test
    void createCourse_asCoach_savesCourse() throws Exception {
        callTool("create_course", "{\"name\": \"Java 2026\"}", coachToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.content[0].text").value(containsString("Java 2026")));

        assertThat(courseRepository.findAll()).anyMatch(course -> course.getName().equals("Java 2026"));
    }

    @Test
    void createCourse_asStudent_isErrorAndNothingSaved() throws Exception {
        long before = courseRepository.count();

        callTool("create_course", "{\"name\": \"Hacked\"}", studentToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.isError").value(true));

        assertThat(courseRepository.count()).isEqualTo(before);
    }

    @Test
    void createCourse_blankName_isErrorAndNothingSaved() throws Exception {
        long before = courseRepository.count();

        callTool("create_course", "{\"name\": \"   \"}", coachToken())
                .andExpect(jsonPath("$.result.isError").value(true));

        assertThat(courseRepository.count()).isEqualTo(before);
    }

    @Test
    void renameCourse_asCoach_changesName() throws Exception {
        Course course = persistCourse("Java");

        callTool("rename_course", "{\"courseId\": %d, \"newName\": \"  Java advanced  \"}".formatted(course.getId()),
                 coachToken())
                .andExpect(jsonPath("$.result.content[0].text").value(containsString("Java advanced")));

        entityManager.flush();
        entityManager.clear();
        assertThat(courseRepository.findById(course.getId())).get()
                                                             .extracting(Course::getName).isEqualTo("Java advanced");
    }

    @Test
    void renameCourse_asStudent_isErrorAndNameUnchanged() throws Exception {
        Course course = persistCourse("Java");

        callTool("rename_course", "{\"courseId\": %d, \"newName\": \"Hacked\"}".formatted(course.getId()),
                 studentToken())
                .andExpect(jsonPath("$.result.isError").value(true));

        entityManager.flush();
        entityManager.clear();
        assertThat(courseRepository.findById(course.getId())).get()
                                                             .extracting(Course::getName).isEqualTo("Java");
    }

    @Test
    void getCourse_asStudent_works() throws Exception {
        Course course = persistCourse("Java");

        callTool("get_course", "{\"courseId\": %d}".formatted(course.getId()), studentToken())
                .andExpect(jsonPath("$.result.content[0].text").value(containsString("Java")));
    }

    @Test
    void getCourse_unknownId_isErrorWithId() throws Exception {
        callTool("get_course", "{\"courseId\": 999999}", coachToken())
                .andExpect(jsonPath("$.result.isError").value(true))
                .andExpect(jsonPath("$.result.content[0].text").value(containsString("999999")));
    }

    @Test
    void listCourses_asStudent_isError() throws Exception {
        callTool("list_courses", "{}", studentToken())
                .andExpect(jsonPath("$.result.isError").value(true));
    }

    @Test
    void listCourses_asCoach_containsCourse() throws Exception {
        persistCourse("Java");

        callTool("list_courses", "{}", coachToken())
                .andExpect(jsonPath("$.result.content[0].text").value(containsString("Java")));
    }

    // ---------- helpers ----------

    private ResultActions callTool(String tool, String argumentsJson, RequestPostProcessor token) throws Exception {
        String body = """
                      {"jsonrpc":"2.0","id":1,"method":"tools/call","params":{"name":"%s","arguments":%s}}
                      """.formatted(tool, argumentsJson);
        return mockMvc.perform(post("/mcp").with(token)
                                           .contentType(MediaType.APPLICATION_JSON)
                                           .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM)
                                           .content(body));
    }

    private RequestPostProcessor studentToken() {
        return jwt().jwt(token -> token.subject("kc-student")).authorities(new SimpleGrantedAuthority("student"));
    }

    private RequestPostProcessor coachToken() {
        return jwt().jwt(token -> token.subject("kc-coach")).authorities(new SimpleGrantedAuthority("coach"));
    }

    private Course persistCourse(String name) {
        Course course = new Course(name);
        entityManager.persist(course);
        entityManager.flush();
        return course;
    }
}