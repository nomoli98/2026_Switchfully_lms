package com.application.lms.studentProfile.controller;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.codelab.domain.Codelab;
import com.application.lms.codelabProgress.domain.CodelabProgress;
import com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum;
import com.application.lms.course.domain.Course;
import com.application.lms.courseModule.domain.CourseModule;
import com.application.lms.exception.CoachDirectoryUnavailableException;
import com.application.lms.keycloak.CoachDirectory;
import com.application.lms.keycloak.KeycloakCoach;
import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClassCourse.domain.SchoolClassCourse;
import com.application.lms.studentProfile.service.FinalAverageService;
import com.application.lms.subModule.domain.SubModule;
import com.application.lms.user.domain.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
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
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum.BUSY;
import static com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum.DONE;
import static com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum.NOT_STARTED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The running class "Java" and the ended class "Java 2025" have the same courses, 4 codelabs:
 * <pre>
 *  Backend  -> Basics  -> Variables (Hello world, FizzBuzz), Loops (While)
 *  Frontend -> Angular -> Components (Counter)
 *  Empty course
 * </pre>
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class StudentProfileControllerIntegrationTest {

    private static final LocalDate TODAY = LocalDate.now();
    private static final LocalDateTime MONDAY = LocalDateTime.of(2026, 12, 7, 10, 0);
    private static final LocalDateTime FRIDAY = LocalDateTime.of(2026, 12, 11, 16, 30);
    private static final String PROFILE_URL = "/users/{id}/profile";
    private static final String CODELABS_URL = "/users/{id}/sub-modules/{subModuleId}/codelabs";

    private static final String MY_CODELABS_URL = "/users/me/sub-modules/{subModuleId}/codelabs";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private FinalAverageService finalAverageService;

    @MockitoBean
    private CoachDirectory coachDirectory;

    private User coach;
    private User anna;
    private SchoolClass java;
    private SchoolClass java2025;
    private SubModule variables;
    private Codelab helloWorld;
    private Codelab fizzBuzz;
    private Codelab whileLoop;
    private Codelab counter;

    @BeforeEach
    void setUp() {
        coach = persistUser("kc-coach");
        anna = persistUser("kc-anna");

        LearningModule basics = persist(new LearningModule("Basics"));
        variables = persist(new SubModule("Variables", basics, 1L));
        SubModule loops = persist(new SubModule("Loops", basics, 2L));
        helloWorld = persist(new Codelab("Hello world", variables, 1L));
        fizzBuzz = persist(new Codelab("FizzBuzz", variables, 2L));
        whileLoop = persist(new Codelab("While", loops, 1L));
        LearningModule angular = persist(new LearningModule("Angular"));
        SubModule components = persist(new SubModule("Components", angular, 1L));
        counter = persist(new Codelab("Counter", components, 1L));

        Course backend = persist(new Course("Backend"));
        Course frontend = persist(new Course("Frontend"));
        Course empty = persist(new Course("Empty course"));
        persist(new CourseModule(backend, basics, 1L));
        persist(new CourseModule(frontend, angular, 1L));

        java = persistClass("Java", TODAY.minusDays(30), TODAY.plusMonths(3));
        java2025 = persistClass("Java 2025", TODAY.minusMonths(12), TODAY.minusDays(1));
        for (SchoolClass schoolClass : Set.of(java, java2025)) {
            persist(new SchoolClassCourse(schoolClass, backend, 1L));
            persist(new SchoolClassCourse(schoolClass, frontend, 2L));
            persist(new SchoolClassCourse(schoolClass, empty, 3L));
        }
    }

    // ---------- GET /users/{id}/profile ----------

    @Test
    void getProfile_returnsTheStudentTheirClassAndTheAverageOfEveryCourse() throws Exception {
        ClassEnrollment enrollment = enroll(java, null);
        progress(enrollment, helloWorld, DONE, MONDAY);
        progress(enrollment, fizzBuzz, BUSY, FRIDAY);
        progress(enrollment, whileLoop, NOT_STARTED, FRIDAY.plusDays(1));
        progress(enrollment, counter, DONE, MONDAY);
        flushAndClear();

        mockMvc.perform(get(PROFILE_URL, anna.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.id").value(anna.getId()))
               .andExpect(jsonPath("$.email").value("kc-anna@example.com"))
               .andExpect(jsonPath("$.displayName").value("kc-anna"))
               .andExpect(jsonPath("$.currentClass.enrollmentId").value(enrollment.getId()))
               .andExpect(jsonPath("$.currentClass.classId").value(java.getId()))
               .andExpect(jsonPath("$.currentClass.className").value("Java"))
               .andExpect(jsonPath("$.currentClass.done").value(2))
               .andExpect(jsonPath("$.currentClass.total").value(4))
               .andExpect(jsonPath("$.currentClass.percentage").value(50))
               .andExpect(jsonPath("$.currentClass.courses[*].name", contains("Backend", "Frontend", "Empty course")))
               .andExpect(jsonPath("$.currentClass.courses[*].moduleCount", contains(1, 1, 0)))
               .andExpect(jsonPath("$.currentClass.courses[*].percentage", contains(33, 100, 0)))
               .andExpect(jsonPath("$.currentClass.courses[*].state",
                                   contains("IN_PROGRESS", "DONE", "NOT_STARTED")))
               .andExpect(jsonPath("$.currentClass.courses[0].lastActivityAt").value("2026-12-11T16:30:00"))
               .andExpect(jsonPath("$.currentClass.courses[2].lastActivityAt").value(nullValue()))
               .andExpect(jsonPath("$.currentClass.modules", hasSize(2)))
               .andExpect(jsonPath("$.currentClass.subModules", hasSize(3)))
               .andExpect(jsonPath("$.pastClasses", hasSize(0)));
    }

    @Test
    void getProfile_progressOfAnEndedClassDoesNotCountInTheCurrentClass() throws Exception {
        ClassEnrollment old = enroll(java2025, TODAY.minusDays(40));
        progress(old, helloWorld, DONE, MONDAY);
        progress(old, fizzBuzz, DONE, MONDAY);
        progress(old, whileLoop, DONE, MONDAY);
        enroll(java, null);
        flushAndClear();

        mockMvc.perform(get(PROFILE_URL, anna.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.currentClass.percentage").value(0))
               .andExpect(jsonPath("$.currentClass.courses[0].state").value("NOT_STARTED"))
               .andExpect(jsonPath("$.pastClasses", hasSize(1)))
               .andExpect(jsonPath("$.pastClasses[0].className").value("Java 2025"))
               .andExpect(jsonPath("$.pastClasses[0].finalAverage").value(75));
    }

    @Test
    void getProfile_classThatEndedYesterday_isAPastClass() throws Exception {
        progress(enroll(java2025, null), helloWorld, DONE, MONDAY);
        flushAndClear();

        mockMvc.perform(get(PROFILE_URL, anna.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.currentClass").value(nullValue()))
               .andExpect(jsonPath("$.pastClasses[0].finalAverage").value(25));
    }

    @Test
    void getProfile_classThatEndsToday_isStillTheCurrentClass() throws Exception {
        SchoolClass endsToday = persistClass("Ends today", TODAY.minusDays(30), TODAY);
        enroll(endsToday, null);
        flushAndClear();

        mockMvc.perform(get(PROFILE_URL, anna.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.currentClass.className").value("Ends today"))
               .andExpect(jsonPath("$.pastClasses", hasSize(0)));
    }

    @Test
    void getProfile_classLeftBeforeItStarted_isNotInTheHistory() throws Exception {
        enroll(java2025, java2025.getStartDate().minusDays(5));
        flushAndClear();

        mockMvc.perform(get(PROFILE_URL, anna.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.pastClasses", hasSize(0)));
    }

    @Test
    void getProfile_unknownStudent_returns404() throws Exception {
        mockMvc.perform(get(PROFILE_URL, 999_999L).with(token("coach")))
               .andExpect(status().isNotFound());
    }

    @Test
    void getProfile_asStudent_returns403() throws Exception {
        mockMvc.perform(get(PROFILE_URL, anna.getId()).with(token("student")))
               .andExpect(status().isForbidden());
    }

    @Test
    void getProfile_withoutToken_returns401() throws Exception {
        mockMvc.perform(get(PROFILE_URL, anna.getId())).andExpect(status().isUnauthorized());
    }

    // ---------- coach or student ----------

    @Test
    void getProfile_userWhoCoachesAClass_isACoach() throws Exception {
        flushAndClear();

        mockMvc.perform(get(PROFILE_URL, coach.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.coach").value(true));
        verifyNoInteractions(coachDirectory);
    }

    @Test
    void getProfile_coachWithoutAClass_isFoundInKeycloak() throws Exception {
        User newCoach = persistUser("kc-new-coach");
        flushAndClear();
        when(coachDirectory.findCoaches()).thenReturn(
                List.of(new KeycloakCoach("kc-new-coach", "kc-new-coach@example.com", "New coach")));

        mockMvc.perform(get(PROFILE_URL, newCoach.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.coach").value(true));
    }

    @Test
    void getProfile_enrolledStudent_isNotACoach_withoutAskingKeycloak() throws Exception {
        enroll(java, null);
        flushAndClear();

        mockMvc.perform(get(PROFILE_URL, anna.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.coach").value(false));
        verifyNoInteractions(coachDirectory);
    }

    @Test
    void getProfile_keycloakIsDown_stillReturnsTheProfile() throws Exception {
        flushAndClear();
        when(coachDirectory.findCoaches()).thenThrow(new CoachDirectoryUnavailableException("Keycloak is down"));

        mockMvc.perform(get(PROFILE_URL, anna.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.coach").value(false));
    }

    // ---------- saved final average ----------

    @Test
    void finalAverage_onceSaved_doesNotChangeWhenACodelabIsAdded() throws Exception {
        ClassEnrollment enrollment = enroll(java2025, null);
        for (Codelab codelab : new Codelab[]{helloWorld, fizzBuzz, whileLoop, counter}) {
            progress(enrollment, codelab, DONE, MONDAY);
        }
        flushAndClear();
        finalAverageService.saveFinalAveragesOfEndedClasses();
        flushAndClear();

        persist(new Codelab("Added later", entityManager.find(SubModule.class, variables.getId()), 3L));
        flushAndClear();
        finalAverageService.saveFinalAveragesOfEndedClasses();
        flushAndClear();

        mockMvc.perform(get(PROFILE_URL, anna.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.pastClasses[0].finalAverage").value(100));
    }

    @Test
    void finalAverage_isNotSavedForARunningClass() {
        ClassEnrollment enrollment = enroll(java, null);
        flushAndClear();

        finalAverageService.saveFinalAveragesOfEndedClasses();
        flushAndClear();

        assertThat(entityManager.find(ClassEnrollment.class, enrollment.getId()).getFinalAverage()).isNull();
    }

    // ---------- GET /users/{id}/sub-modules/{subModuleId}/codelabs ----------

    @Test
    void getCodelabs_returnsEveryCodelabInOrder_alsoWithoutProgress() throws Exception {
        progress(enroll(java, null), fizzBuzz, BUSY, FRIDAY);
        flushAndClear();

        mockMvc.perform(get(CODELABS_URL, anna.getId(), variables.getId()).with(token("coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[*].name", contains("Hello world", "FizzBuzz")))
               .andExpect(jsonPath("$[*].status", contains("NOT_STARTED", "BUSY")))
               .andExpect(jsonPath("$[0].lastActivityAt").value(nullValue()))
               .andExpect(jsonPath("$[1].lastActivityAt").value("2026-12-11T16:30:00"));
    }

    @Test
    void getCodelabs_studentWithoutCurrentClass_returns404() throws Exception {
        mockMvc.perform(get(CODELABS_URL, anna.getId(), variables.getId()).with(token("coach")))
               .andExpect(status().isNotFound());
    }

    @Test
    void getCodelabs_asStudent_returns403() throws Exception {
        mockMvc.perform(get(CODELABS_URL, anna.getId(), variables.getId()).with(token("student")))
               .andExpect(status().isForbidden());
    }

    // ---------- the logged in student: /users/me ----------

    @Test
    void getMyProfile_returnsTheProfileOfTheLoggedInStudent() throws Exception {
        progress(enroll(java, null), helloWorld, DONE, MONDAY);
        flushAndClear();

        mockMvc.perform(get("/users/me/profile").with(annaToken()))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.id").value(anna.getId()))
               .andExpect(jsonPath("$.coach").value(false))
               .andExpect(jsonPath("$.currentClass.percentage").value(25))
               .andExpect(jsonPath("$.currentClass.running").value(true));
    }

    @Test
    void getMyProfile_classThatHasNotStarted_isNotRunning() throws Exception {
        enroll(persistClass("Next", TODAY.plusDays(1), TODAY.plusMonths(6)), null);
        flushAndClear();

        mockMvc.perform(get("/users/me/profile").with(annaToken()))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.currentClass.className").value("Next"))
               .andExpect(jsonPath("$.currentClass.running").value(false));
    }

    @Test
    void getMyProfile_asCoach_returns403() throws Exception {
        mockMvc.perform(get("/users/me/profile").with(token("coach"))).andExpect(status().isForbidden());
    }

    @Test
    void getMyCodelabs_makesTheMissingProgress_onlyOnce() throws Exception {
        CodelabProgress existing = progress(enroll(java, null), helloWorld, BUSY, MONDAY);
        flushAndClear();

        for (int i = 0; i < 2; i++) {
            mockMvc.perform(get(MY_CODELABS_URL, variables.getId()).with(annaToken()))
                   .andExpect(status().isOk())
                   .andExpect(jsonPath("$[*].name", contains("Hello world", "FizzBuzz")))
                   .andExpect(jsonPath("$[0].progressId").value(existing.getId()))
                   .andExpect(jsonPath("$[1].progressId").isNumber())
                   .andExpect(jsonPath("$[1].status").value("NOT_STARTED"));
            flushAndClear();
        }

        assertThat(entityManager.createQuery("SELECT COUNT(cp) FROM CodelabProgress cp", Long.class)
                                .getSingleResult()).isEqualTo(2);
    }

    @Test
    void getMyCodelabs_subModuleOutsideTheClass_returns404() throws Exception {
        enroll(java, null);
        LearningModule otherModule = persist(new LearningModule("Other"));
        SubModule other = persist(new SubModule("Other", otherModule, 1L));
        flushAndClear();

        mockMvc.perform(get(MY_CODELABS_URL, other.getId()).with(annaToken())).andExpect(status().isNotFound());
    }

    // ---------- changing a status ----------

    @Test
    void updateStatus_whileTheClassIsRunning_isAllowed() throws Exception {
        assertUpdateReturns(progress(enroll(java, null), helloWorld, BUSY, MONDAY), 200, DONE);
    }

    @Test
    void updateStatus_afterTheClassEnded_returns409() throws Exception {
        assertUpdateReturns(progress(enroll(java2025, null), helloWorld, BUSY, MONDAY), 409, BUSY);
    }

    @Test
    void updateStatus_beforeTheClassStarts_returns409() throws Exception {
        SchoolClass next = persistClass("Next", TODAY.plusDays(1), TODAY.plusMonths(6));
        assertUpdateReturns(progress(enroll(next, null), helloWorld, BUSY, MONDAY), 409, BUSY);
    }

    @Test
    void updateStatus_afterLeavingTheClass_returns409() throws Exception {
        assertUpdateReturns(progress(enroll(java, TODAY), helloWorld, BUSY, MONDAY), 409, BUSY);
    }

    private void assertUpdateReturns(CodelabProgress progress, int httpStatus,
                                     CodelabProgressStatusEnum storedStatus) throws Exception {
        flushAndClear();

        mockMvc.perform(put("/progress/{id}/edit", progress.getId()).with(annaToken())
                                                                    .contentType(MediaType.APPLICATION_JSON)
                                                                    .content("{\"statusEnum\": \"DONE\"}"))
               .andExpect(status().is(httpStatus));
        flushAndClear();

        assertThat(entityManager.find(CodelabProgress.class, progress.getId()).getStatus()).isEqualTo(storedStatus);
    }

    // ---------- helpers ----------

    private RequestPostProcessor annaToken() {
        return jwt().jwt(token -> token.subject("kc-anna")).authorities(new SimpleGrantedAuthority("student"));
    }

    private RequestPostProcessor token(String role) {
        return jwt().jwt(token -> token.subject("kc-" + role)).authorities(new SimpleGrantedAuthority(role));
    }

    private <T> T persist(T entity) {
        entityManager.persist(entity);
        return entity;
    }

    private User persistUser(String keycloakId) {
        return persist(new User(keycloakId, keycloakId + "@example.com", keycloakId));
    }

    private SchoolClass persistClass(String name, LocalDate start, LocalDate end) {
        return persist(new SchoolClass(name, start, end, Set.of(coach)));
    }

    private ClassEnrollment enroll(SchoolClass schoolClass, LocalDate leftAt) {
        return persist(new ClassEnrollment(anna, schoolClass, schoolClass.getStartDate().minusDays(10), leftAt));
    }

    private CodelabProgress progress(ClassEnrollment enrollment, Codelab codelab,
                                     CodelabProgressStatusEnum status, LocalDateTime updatedAt) {
        return persist(new CodelabProgress(enrollment, codelab, status, updatedAt));
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
