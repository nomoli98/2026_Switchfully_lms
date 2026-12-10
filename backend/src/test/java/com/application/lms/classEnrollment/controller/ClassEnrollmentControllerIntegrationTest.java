package com.application.lms.classEnrollment.controller;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.user.domain.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ClassEnrollmentControllerIntegrationTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 9);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @TestBean
    private Clock clock;

    static Clock clock() {
        return Clock.fixed(Instant.parse("2026-12-09T10:00:00Z"), ZoneOffset.UTC);
    }

    @Test
    void getCurrentEnrollment_studentInAClass_returnsTheClass() throws Exception {
        User student = persistUser("kc-student");
        SchoolClass java = persistClass("Java Spring 2027", TODAY.plusDays(30));
        entityManager.persist(new ClassEnrollment(student, java, TODAY.minusDays(1), null));
        flushAndClear();

        mockMvc.perform(get("/class-enrollments/me").with(studentToken("kc-student")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.schoolClass.id").value(java.getId()))
               .andExpect(jsonPath("$.schoolClass.name").value("Java Spring 2027"))
               .andExpect(jsonPath("$.leftAt").doesNotExist());
    }

    @Test
    void getCurrentEnrollment_studentWithoutClass_returns204() throws Exception {
        persistUser("kc-student");
        flushAndClear();

        mockMvc.perform(get("/class-enrollments/me").with(studentToken("kc-student")))
               .andExpect(status().isNoContent());
    }

    @Test
    void enroll_asStudent_createsTheEnrollment() throws Exception {
        persistUser("kc-student");
        SchoolClass java = persistClass("Java Spring 2027", TODAY.plusDays(30));
        flushAndClear();

        mockMvc.perform(post("/class-enrollments").with(studentToken("kc-student"))
                                                  .contentType(MediaType.APPLICATION_JSON)
                                                  .content("{\"classId\": " + java.getId() + "}"))
               .andExpect(status().isCreated())
               .andExpect(jsonPath("$.schoolClass.id").value(java.getId()))
               .andExpect(jsonPath("$.joinedAt").value("2026-12-09"));
    }

    @Test
    void enroll_whenAlreadyInAClass_movesTheStudent() throws Exception {
        User student = persistUser("kc-student");
        SchoolClass oldClass = persistClass("Old", TODAY.plusDays(10));
        SchoolClass newClass = persistClass("New", TODAY.plusDays(30));
        entityManager.persist(new ClassEnrollment(student, oldClass, TODAY.minusDays(3), null));
        flushAndClear();

        mockMvc.perform(post("/class-enrollments").with(studentToken("kc-student"))
                                                  .contentType(MediaType.APPLICATION_JSON)
                                                  .content("{\"classId\": " + newClass.getId() + "}"))
               .andExpect(status().isCreated())
               .andExpect(jsonPath("$.schoolClass.name").value("New"));
        flushAndClear();

        List<ClassEnrollment> enrollments = entityManager
                .createQuery("select e from ClassEnrollment e where e.student.keycloakId = 'kc-student'", ClassEnrollment.class)
                .getResultList();
        assertThat(enrollments).hasSize(2);
        assertThat(enrollments).filteredOn(e -> e.getLeftAt() == null)
                               .extracting(e -> e.getSchoolClass().getName())
                               .containsExactly("New");
    }

    @Test
    void enroll_classAlreadyStarted_returns409() throws Exception {
        persistUser("kc-student");
        SchoolClass started = persistClass("Started", TODAY.minusDays(1));
        flushAndClear();

        mockMvc.perform(post("/class-enrollments").with(studentToken("kc-student"))
                                                  .contentType(MediaType.APPLICATION_JSON)
                                                  .content("{\"classId\": " + started.getId() + "}"))
               .andExpect(status().isConflict());
    }

    @Test
    void enroll_withoutClassId_returns400() throws Exception {
        persistUser("kc-student");
        flushAndClear();

        mockMvc.perform(post("/class-enrollments").with(studentToken("kc-student"))
                                                  .contentType(MediaType.APPLICATION_JSON)
                                                  .content("{}"))
               .andExpect(status().isBadRequest());
    }

    @Test
    void enroll_asCoach_returns403() throws Exception {
        SchoolClass java = persistClass("Java", TODAY.plusDays(30));
        flushAndClear();

        mockMvc.perform(post("/class-enrollments").with(jwt().jwt(t -> t.subject("kc-coach"))
                                                             .authorities(new SimpleGrantedAuthority("coach")))
                                                  .contentType(MediaType.APPLICATION_JSON)
                                                  .content("{\"classId\": " + java.getId() + "}"))
               .andExpect(status().isForbidden());
    }

    private RequestPostProcessor studentToken(String keycloakId) {
        return jwt().jwt(token -> token.subject(keycloakId))
                    .authorities(new SimpleGrantedAuthority("student"));
    }

    private User persistUser(String keycloakId) {
        User user = new User(keycloakId, keycloakId + "@example.com", keycloakId);
        entityManager.persist(user);
        return user;
    }

    private SchoolClass persistClass(String name, LocalDate start) {
        SchoolClass schoolClass = new SchoolClass(name, start, start.plusMonths(6), new HashSet<>());
        entityManager.persist(schoolClass);
        return schoolClass;
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
