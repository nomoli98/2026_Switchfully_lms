package com.application.lms.schoolClassCoach.controller;

import com.application.lms.exception.CoachDirectoryUnavailableException;
import com.application.lms.keycloak.CoachDirectory;
import com.application.lms.keycloak.KeycloakCoach;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.user.domain.User;
import com.application.lms.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SchoolClassCoachControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private UserRepository userRepository;

    /** Replaces KeycloakAdminClient in the context: Keycloak is never called. */
    @MockitoBean
    private CoachDirectory coachDirectory;

    private static final KeycloakCoach ANNA_IN_KEYCLOAK = new KeycloakCoach("kc-anna", "anna@example.com", "Anna");
    private static final KeycloakCoach BOB_IN_KEYCLOAK = new KeycloakCoach("kc-bob", "bob@example.com", "Bob");
    private static final KeycloakCoach CHARLIE_IN_KEYCLOAK =
            new KeycloakCoach("kc-charlie", "charlie@example.com", "Charlie");

    // ---------- GET /class/{classId}/assignable-coaches ----------

    @Test
    void getAssignableCoaches_asCoachOfTheClass_returnsEveryCoachSortedWithAssignedFlag() throws Exception {
        User anna = persistUser("kc-anna", "Anna");
        SchoolClass schoolClass = persistClass(anna);
        flushAndClear();
        when(coachDirectory.findCoaches()).thenReturn(List.of(CHARLIE_IN_KEYCLOAK, BOB_IN_KEYCLOAK, ANNA_IN_KEYCLOAK));

        mockMvc.perform(get("/class/{classId}/assignable-coaches", schoolClass.getId()).with(coachToken("kc-anna")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].keycloakId").value("kc-anna"))
                .andExpect(jsonPath("$[0].displayName").value("Anna"))
                .andExpect(jsonPath("$[0].email").value("anna@example.com"))
                .andExpect(jsonPath("$[0].assigned").value(true))
                .andExpect(jsonPath("$[1].keycloakId").value("kc-bob"))
                .andExpect(jsonPath("$[1].assigned").value(false))
                .andExpect(jsonPath("$[2].keycloakId").value("kc-charlie"))
                .andExpect(jsonPath("$[2].assigned").value(false));
    }

    @Test
    void getAssignableCoaches_asCoachOfAnotherClass_returns403() throws Exception {
        SchoolClass schoolClass = persistClass(persistUser("kc-anna", "Anna"));
        flushAndClear();

        mockMvc.perform(get("/class/{classId}/assignable-coaches", schoolClass.getId()).with(coachToken("kc-bob")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(coachDirectory);
    }

    @Test
    void getAssignableCoaches_asStudent_returns403() throws Exception {
        SchoolClass schoolClass = persistClass(persistUser("kc-anna", "Anna"));
        flushAndClear();

        mockMvc.perform(get("/class/{classId}/assignable-coaches", schoolClass.getId()).with(studentToken()))
                .andExpect(status().isForbidden());
    }

    @Test
    void getAssignableCoaches_unknownClass_returns404() throws Exception {
        mockMvc.perform(get("/class/{classId}/assignable-coaches", 999_999L).with(coachToken("kc-anna")))
                .andExpect(status().isNotFound());
    }

    @Test
    void getAssignableCoaches_keycloakUnavailable_returns503() throws Exception {
        SchoolClass schoolClass = persistClass(persistUser("kc-anna", "Anna"));
        flushAndClear();
        when(coachDirectory.findCoaches()).thenThrow(new CoachDirectoryUnavailableException("Keycloak is down"));

        mockMvc.perform(get("/class/{classId}/assignable-coaches", schoolClass.getId()).with(coachToken("kc-anna")))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void getAssignableCoaches_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/class/{classId}/assignable-coaches", 1L))
                .andExpect(status().isUnauthorized());
    }

    // ---------- POST /class/{classId}/coaches ----------

    @Test
    void addCoaches_asCoachOfTheClass_addsAnExistingUserAndCreatesTheOneWhoNeverLoggedIn() throws Exception {
        User anna = persistUser("kc-anna", "Anna");
        persistUser("kc-bob", "Bob");
        SchoolClass schoolClass = persistClass(anna);
        flushAndClear();
        when(coachDirectory.findCoaches()).thenReturn(List.of(ANNA_IN_KEYCLOAK, BOB_IN_KEYCLOAK, CHARLIE_IN_KEYCLOAK));

        mockMvc.perform(post("/class/{classId}/coaches", schoolClass.getId()).with(coachToken("kc-anna"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(keycloakIdsBody("kc-bob", "kc-charlie")))
                .andExpect(status().isOk());

        flushAndClear();
        assertThat(coachKeycloakIdsOf(schoolClass)).containsExactlyInAnyOrder("kc-anna", "kc-bob", "kc-charlie");
        assertThat(userRepository.findByKeycloakId("kc-charlie"))
                .hasValueSatisfying(charlie -> {
                    assertThat(charlie.getEmail()).isEqualTo("charlie@example.com");
                    assertThat(charlie.getDisplayName()).isEqualTo("Charlie");
                });
    }

    @Test
    void addCoaches_withAUserWhoIsNotACoach_returns400AndAddsNobody() throws Exception {
        User anna = persistUser("kc-anna", "Anna");
        persistUser("kc-bob", "Bob");
        SchoolClass schoolClass = persistClass(anna);
        flushAndClear();
        when(coachDirectory.findCoaches()).thenReturn(List.of(ANNA_IN_KEYCLOAK, BOB_IN_KEYCLOAK));

        mockMvc.perform(post("/class/{classId}/coaches", schoolClass.getId()).with(coachToken("kc-anna"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(keycloakIdsBody("kc-bob", "kc-student")))
                .andExpect(status().isBadRequest());

        flushAndClear();
        assertThat(coachKeycloakIdsOf(schoolClass)).containsExactly("kc-anna");
    }

    @Test
    void addCoaches_withEmptyList_returns400() throws Exception {
        SchoolClass schoolClass = persistClass(persistUser("kc-anna", "Anna"));
        flushAndClear();

        mockMvc.perform(post("/class/{classId}/coaches", schoolClass.getId()).with(coachToken("kc-anna"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                                                                     { "keycloakIds": [] }
                                                                                     """))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(coachDirectory);
    }

    @Test
    void addCoaches_asCoachOfAnotherClass_returns403() throws Exception {
        SchoolClass schoolClass = persistClass(persistUser("kc-anna", "Anna"));
        flushAndClear();

        mockMvc.perform(post("/class/{classId}/coaches", schoolClass.getId()).with(coachToken("kc-bob"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(keycloakIdsBody("kc-bob")))
                .andExpect(status().isForbidden());

        flushAndClear();
        assertThat(coachKeycloakIdsOf(schoolClass)).containsExactly("kc-anna");
    }

    @Test
    void addCoaches_asStudent_returns403() throws Exception {
        SchoolClass schoolClass = persistClass(persistUser("kc-anna", "Anna"));
        flushAndClear();

        mockMvc.perform(post("/class/{classId}/coaches", schoolClass.getId()).with(studentToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(keycloakIdsBody("kc-bob")))
                .andExpect(status().isForbidden());
    }

    @Test
    void addCoaches_withoutToken_returns401() throws Exception {
        mockMvc.perform(post("/class/{classId}/coaches", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(keycloakIdsBody("kc-bob")))
                .andExpect(status().isUnauthorized());
    }

    // ---------- DELETE /class/{classId}/coach/{coachId} ----------

    @Test
    void removeCoach_asCoachOfTheClass_removesTheCoach() throws Exception {
        User anna = persistUser("kc-anna", "Anna");
        User bob = persistUser("kc-bob", "Bob");
        SchoolClass schoolClass = persistClass(anna, bob);
        flushAndClear();

        mockMvc.perform(delete("/class/{classId}/coach/{coachId}", schoolClass.getId(), bob.getId())
                        .with(coachToken("kc-anna")))
                .andExpect(status().isOk());

        flushAndClear();
        assertThat(coachKeycloakIdsOf(schoolClass)).containsExactly("kc-anna");
        verifyNoInteractions(coachDirectory);
    }

    @Test
    void removeCoach_lastCoach_returns409AndKeepsHim() throws Exception {
        User anna = persistUser("kc-anna", "Anna");
        SchoolClass schoolClass = persistClass(anna);
        flushAndClear();

        mockMvc.perform(delete("/class/{classId}/coach/{coachId}", schoolClass.getId(), anna.getId())
                        .with(coachToken("kc-anna")))
                .andExpect(status().isConflict());

        flushAndClear();
        assertThat(coachKeycloakIdsOf(schoolClass)).containsExactly("kc-anna");
    }

    @Test
    void removeCoach_coachNotInTheClass_returns404() throws Exception {
        SchoolClass schoolClass = persistClass(persistUser("kc-anna", "Anna"), persistUser("kc-bob", "Bob"));
        flushAndClear();

        mockMvc.perform(delete("/class/{classId}/coach/{coachId}", schoolClass.getId(), 999_999L)
                        .with(coachToken("kc-anna")))
                .andExpect(status().isNotFound());
    }

    @Test
    void removeCoach_asCoachOfAnotherClass_returns403() throws Exception {
        User anna = persistUser("kc-anna", "Anna");
        User bob = persistUser("kc-bob", "Bob");
        SchoolClass schoolClass = persistClass(anna, bob);
        flushAndClear();

        mockMvc.perform(delete("/class/{classId}/coach/{coachId}", schoolClass.getId(), bob.getId())
                        .with(coachToken("kc-outsider")))
                .andExpect(status().isForbidden());

        flushAndClear();
        assertThat(coachKeycloakIdsOf(schoolClass)).containsExactlyInAnyOrder("kc-anna", "kc-bob");
    }

    @Test
    void removeCoach_asStudent_returns403() throws Exception {
        User anna = persistUser("kc-anna", "Anna");
        User bob = persistUser("kc-bob", "Bob");
        SchoolClass schoolClass = persistClass(anna, bob);
        flushAndClear();

        mockMvc.perform(delete("/class/{classId}/coach/{coachId}", schoolClass.getId(), bob.getId())
                        .with(studentToken()))
                .andExpect(status().isForbidden());
    }

    @Test
    void removeCoach_withoutToken_returns401() throws Exception {
        mockMvc.perform(delete("/class/{classId}/coach/{coachId}", 1L, 2L))
                .andExpect(status().isUnauthorized());
    }

    // ---------- helpers ----------

    private static String keycloakIdsBody(String... keycloakIds) {
        String ids = String.join("\", \"", keycloakIds);
        return """
                { "keycloakIds": ["%s"] }
                """.formatted(ids);
    }

    private RequestPostProcessor coachToken(String keycloakId) {
        return jwt().jwt(token -> token.subject(keycloakId))
                .authorities(new SimpleGrantedAuthority("coach"));
    }

    private RequestPostProcessor studentToken() {
        return jwt().jwt(token -> token.subject("kc-student"))
                .authorities(new SimpleGrantedAuthority("student"));
    }

    private User persistUser(String keycloakId, String displayName) {
        User user = new User(keycloakId, keycloakId + "@example.com", displayName);
        entityManager.persist(user);
        return user;
    }

    private SchoolClass persistClass(User... coaches) {
        SchoolClass schoolClass = new SchoolClass("Java Fall 2026", LocalDate.of(2026, 9, 1),
                LocalDate.of(2027, 1, 31), new HashSet<>(Set.of(coaches)));
        entityManager.persist(schoolClass);
        return schoolClass;
    }

    /** Reads the coaches from the database (call flushAndClear() first). */
    private List<String> coachKeycloakIdsOf(SchoolClass schoolClass) {
        return entityManager.find(SchoolClass.class, schoolClass.getId())
                .getCoaches().stream()
                .map(User::getKeycloakId)
                .toList();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}