package com.application.lms.codelabProgress.controller;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.codelab.domain.Codelab;
import com.application.lms.codelabProgress.domain.CodelabProgress;
import com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum;
import com.application.lms.course.domain.Course;
import com.application.lms.courseModule.domain.CourseModule;
import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClassCourse.domain.SchoolClassCourse;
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
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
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
class CodelabProgressControllerIntegrationTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 9);
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 9, 10, 0);
    private static final LocalDateTime LAST_WEEK = NOW.minusDays(7);
    private static final String UPDATE_URL = "/progress/{id}/edit";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @TestBean
    private Clock clock;

    static Clock clock() {
        return Clock.fixed(Instant.parse("2026-12-09T10:00:00Z"), ZoneOffset.UTC);
    }

    private Codelab helloWorld;
    private Codelab fizzBuzz;

    @BeforeEach
    void setUp() {
        LearningModule module = persist(new LearningModule("Basics"));
        SubModule variables = persist(new SubModule("Variables", module, 1L));
        helloWorld = persist(new Codelab("Hello world", variables, 1L));
        fizzBuzz = persist(new Codelab("FizzBuzz", variables, 2L));
    }

    // ---------- PUT /progress/{id}/edit ----------

    @Test
    void updateCodelabProgress_asStudent_returnsTheNewStatus() throws Exception {
        User anna = persistUser("kc-anna");
        SchoolClass java = persistClass("Java");
        CodelabProgress progress = progress(enroll(anna, java, null), helloWorld, CodelabProgressStatusEnum.NOT_STARTED);
        flushAndClear();

        mockMvc.perform(put(UPDATE_URL, progress.getId()).with(studentToken("kc-anna"))
                                                         .contentType(MediaType.APPLICATION_JSON)
                                                         .content(statusBody("BUSY")))
               .andExpect(status().isOk())
               .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
               .andExpect(jsonPath("$.progressId").value(progress.getId()))
               .andExpect(jsonPath("$.studentId").value(anna.getId()))
               .andExpect(jsonPath("$.classId").value(java.getId()))
               .andExpect(jsonPath("$.codelabId").value(helloWorld.getId()))
               .andExpect(jsonPath("$.status").value("BUSY"));
    }

    @Test
    void updateCodelabProgress_storesTheStatusAndTheTimeOfTheChange() throws Exception {
        CodelabProgress progress = progress(enroll(persistUser("kc-anna"), persistClass("Java"), null),
                                            helloWorld, CodelabProgressStatusEnum.NOT_STARTED);
        flushAndClear();

        mockMvc.perform(put(UPDATE_URL, progress.getId()).with(studentToken("kc-anna"))
                                                         .contentType(MediaType.APPLICATION_JSON)
                                                         .content(statusBody("FEEDBACK_NEEDED")))
               .andExpect(status().isOk());
        flushAndClear();

        CodelabProgress stored = entityManager.find(CodelabProgress.class, progress.getId());
        assertThat(stored.getStatus()).isEqualTo(CodelabProgressStatusEnum.FEEDBACK_NEEDED);
        assertThat(stored.getUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void updateCodelabProgress_progressOfAnotherStudent_returns403AndKeepsTheStatus() throws Exception {
        CodelabProgress progress = progress(enroll(persistUser("kc-anna"), persistClass("Java"), null),
                                            helloWorld, CodelabProgressStatusEnum.NOT_STARTED);
        persistUser("kc-bob");
        flushAndClear();

        mockMvc.perform(put(UPDATE_URL, progress.getId()).with(studentToken("kc-bob"))
                                                         .contentType(MediaType.APPLICATION_JSON)
                                                         .content(statusBody("DONE")))
               .andExpect(status().isForbidden());
        flushAndClear();

        assertThat(entityManager.find(CodelabProgress.class, progress.getId()).getStatus())
                .isEqualTo(CodelabProgressStatusEnum.NOT_STARTED);
    }

    @Test
    void updateCodelabProgress_unknownId_returns404() throws Exception {
        mockMvc.perform(put(UPDATE_URL, 999_999L).with(studentToken("kc-anna"))
                                                 .contentType(MediaType.APPLICATION_JSON)
                                                 .content(statusBody("DONE")))
               .andExpect(status().isNotFound())
               .andExpect(jsonPath("$.detail").value("No codelab progress was found for id: 999999"));
    }

    @Test
    void updateCodelabProgress_unknownStatus_returns400() throws Exception {
        CodelabProgress progress = progress(enroll(persistUser("kc-anna"), persistClass("Java"), null),
                                            helloWorld, CodelabProgressStatusEnum.NOT_STARTED);
        flushAndClear();

        mockMvc.perform(put(UPDATE_URL, progress.getId()).with(studentToken("kc-anna"))
                                                         .contentType(MediaType.APPLICATION_JSON)
                                                         .content(statusBody("SLEEPING")))
               .andExpect(status().isBadRequest());
    }

    @Test
    void updateCodelabProgress_withoutStatus_returns400() throws Exception {
        CodelabProgress progress = progress(enroll(persistUser("kc-anna"), persistClass("Java"), null),
                                            helloWorld, CodelabProgressStatusEnum.NOT_STARTED);
        flushAndClear();

        mockMvc.perform(put(UPDATE_URL, progress.getId()).with(studentToken("kc-anna"))
                                                         .contentType(MediaType.APPLICATION_JSON)
                                                         .content("{}"))
               .andExpect(status().isBadRequest());
    }

    @Test
    void updateCodelabProgress_nonNumericId_returns400() throws Exception {
        mockMvc.perform(put(UPDATE_URL, "abc").with(studentToken("kc-anna"))
                                              .contentType(MediaType.APPLICATION_JSON)
                                              .content(statusBody("DONE")))
               .andExpect(status().isBadRequest());
    }

    @Test
    void updateCodelabProgress_asCoach_returns403() throws Exception {
        mockMvc.perform(put(UPDATE_URL, 1L).with(coachToken("kc-coach"))
                                           .contentType(MediaType.APPLICATION_JSON)
                                           .content(statusBody("DONE")))
               .andExpect(status().isForbidden());
    }

    @Test
    void updateCodelabProgress_withoutToken_returns401() throws Exception {
        mockMvc.perform(put(UPDATE_URL, 1L).contentType(MediaType.APPLICATION_JSON)
                                           .content(statusBody("DONE")))
               .andExpect(status().isUnauthorized());
    }

    // ---------- GET /progress/student/mine ----------

    @Test
    void getMyCodelabProgress_returnsOnlyTheProgressOfTheLoggedInStudent() throws Exception {
        User anna = persistUser("kc-anna");
        SchoolClass java = persistClass("Java");
        ClassEnrollment annaInJava = enroll(anna, java, null);
        progress(annaInJava, helloWorld, CodelabProgressStatusEnum.DONE);
        progress(annaInJava, fizzBuzz, CodelabProgressStatusEnum.BUSY);
        progress(enroll(persistUser("kc-bob"), java, null), helloWorld, CodelabProgressStatusEnum.STUCK);
        flushAndClear();

        mockMvc.perform(get("/progress/student/mine").with(studentToken("kc-anna")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$", hasSize(2)))
               .andExpect(jsonPath("$[*].studentId", everyItem(is(anna.getId().intValue()))))
               .andExpect(jsonPath("$[*].status", containsInAnyOrder("DONE", "BUSY")));
    }

    @Test
    void getMyCodelabProgress_studentWithoutProgress_returnsEmptyArray() throws Exception {
        persistUser("kc-anna");
        flushAndClear();

        mockMvc.perform(get("/progress/student/mine").with(studentToken("kc-anna")))
               .andExpect(status().isOk())
               .andExpect(content().json("[]"));
    }

    @Test
    void getMyCodelabProgress_asCoach_returns403() throws Exception {
        mockMvc.perform(get("/progress/student/mine").with(coachToken("kc-coach")))
               .andExpect(status().isForbidden());
    }

    @Test
    void getMyCodelabProgress_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/progress/student/mine"))
               .andExpect(status().isUnauthorized());
    }

    // ---------- GET /progress/student/{id} ----------

    @Test
    void getAllProgressByStudent_asCoach_returnsTheProgressOfThatStudent() throws Exception {
        User anna = persistUser("kc-anna");
        SchoolClass java = persistClass("Java");
        progress(enroll(anna, java, null), helloWorld, CodelabProgressStatusEnum.TESTING);
        progress(enroll(persistUser("kc-bob"), java, null), helloWorld, CodelabProgressStatusEnum.DONE);
        flushAndClear();

        mockMvc.perform(get("/progress/student/{id}", anna.getId()).with(coachToken("kc-coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$", hasSize(1)))
               .andExpect(jsonPath("$[0].studentId").value(anna.getId()))
               .andExpect(jsonPath("$[0].codelabId").value(helloWorld.getId()))
               .andExpect(jsonPath("$[0].status").value("TESTING"));
    }

    @Test
    void getAllProgressByStudent_unknownStudent_returnsEmptyArray() throws Exception {
        mockMvc.perform(get("/progress/student/{id}", 999_999L).with(coachToken("kc-coach")))
               .andExpect(status().isOk())
               .andExpect(content().json("[]"));
    }

    @Test
    void getAllProgressByStudent_asStudent_returns403() throws Exception {
        mockMvc.perform(get("/progress/student/{id}", 1L).with(studentToken("kc-anna")))
               .andExpect(status().isForbidden());
    }

    // ---------- GET /progress/coach/{id} ----------

    @Test
    void getAllProgressByCoach_returnsTheProgressOfCurrentStudentsInTheCoachesClasses() throws Exception {
        User coach = persistUser("kc-coach");
        SchoolClass java = persistClass("Java", coach);
        SchoolClass dotnet = persistClass(".NET");
        User anna = persistUser("kc-anna");
        progress(enroll(anna, java, null), helloWorld, CodelabProgressStatusEnum.BUSY);
        progress(enroll(persistUser("kc-left"), java, TODAY.minusDays(1)), helloWorld, CodelabProgressStatusEnum.BUSY);
        progress(enroll(persistUser("kc-bob"), dotnet, null), helloWorld, CodelabProgressStatusEnum.BUSY);
        flushAndClear();

        mockMvc.perform(get("/progress/coach/{id}", coach.getId()).with(coachToken("kc-coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$", hasSize(1)))
               .andExpect(jsonPath("$[0].studentId").value(anna.getId()))
               .andExpect(jsonPath("$[0].classId").value(java.getId()));
    }

    @Test
    void getAllProgressByCoach_asStudent_returns403() throws Exception {
        mockMvc.perform(get("/progress/coach/{id}", 1L).with(studentToken("kc-anna")))
               .andExpect(status().isForbidden());
    }

    // ---------- GET /progress/coach/mine ----------

    @Test
    void getMyCoachProgress_returnsProgressOfCurrentStudentsInTheLoggedInCoachesClasses() throws Exception {
        User coach = persistUser("kc-coach");
        SchoolClass java = persistClass("Java", coach);
        SchoolClass dotnet = persistClass(".NET", persistUser("kc-other-coach"));
        User anna = persistUser("kc-anna");
        ClassEnrollment annaInJava = enroll(anna, java, null);
        progress(annaInJava, helloWorld, CodelabProgressStatusEnum.BUSY);
        progress(annaInJava, fizzBuzz, CodelabProgressStatusEnum.DONE);
        progress(enroll(persistUser("kc-left"), java, TODAY.minusDays(1)), helloWorld, CodelabProgressStatusEnum.BUSY);
        progress(enroll(persistUser("kc-bob"), dotnet, null), helloWorld, CodelabProgressStatusEnum.BUSY);
        flushAndClear();

        mockMvc.perform(get("/progress/coach/mine").with(coachToken("kc-coach")))
               .andExpect(status().isOk())
               .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
               .andExpect(jsonPath("$", hasSize(2)))
               .andExpect(jsonPath("$[*].studentId", everyItem(is(anna.getId().intValue()))))
               .andExpect(jsonPath("$[*].classId", everyItem(is(java.getId().intValue()))))
               .andExpect(jsonPath("$[*].status", containsInAnyOrder("BUSY", "DONE")));
    }

    @Test
    void getMyCoachProgress_anotherCoach_doesNotSeeThatClass() throws Exception {
        User coach = persistUser("kc-coach");
        persistUser("kc-other-coach");
        progress(enroll(persistUser("kc-anna"), persistClass("Java", coach), null), helloWorld, CodelabProgressStatusEnum.BUSY);
        flushAndClear();

        mockMvc.perform(get("/progress/coach/mine").with(coachToken("kc-other-coach")))
               .andExpect(status().isOk())
               .andExpect(content().json("[]"));
    }

    @Test
    void getMyCoachProgress_coachWithoutClasses_returnsEmptyArray() throws Exception {
        persistUser("kc-coach");
        flushAndClear();

        mockMvc.perform(get("/progress/coach/mine").with(coachToken("kc-coach")))
               .andExpect(status().isOk())
               .andExpect(content().json("[]"));
    }

    @Test
    void getMyCoachProgress_asStudent_returns403() throws Exception {
        mockMvc.perform(get("/progress/coach/mine").with(studentToken("kc-anna")))
               .andExpect(status().isForbidden());
    }

    @Test
    void getMyCoachProgress_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/progress/coach/mine"))
               .andExpect(status().isUnauthorized());
    }

    // ---------- GET /progress/codelab/{id} ----------

    @Test
    void getAllProgressByCodelabs_returnsCurrentStudentsOrderedByClassName() throws Exception {
        User inPython = persistUser("kc-python");
        User inJava = persistUser("kc-java");
        progress(enroll(inPython, persistClass("Python"), null), helloWorld, CodelabProgressStatusEnum.DONE);
        progress(enroll(inJava, persistClass("Java"), null), helloWorld, CodelabProgressStatusEnum.STUCK);
        progress(enroll(persistUser("kc-other-lab"), persistClass("Go"), null), fizzBuzz, CodelabProgressStatusEnum.DONE);
        flushAndClear();

        mockMvc.perform(get("/progress/codelab/{id}", helloWorld.getId()).with(coachToken("kc-coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$", hasSize(2)))
               .andExpect(jsonPath("$[0].studentId").value(inJava.getId()))
               .andExpect(jsonPath("$[0].status").value("STUCK"))
               .andExpect(jsonPath("$[1].studentId").value(inPython.getId()))
               .andExpect(jsonPath("$[1].status").value("DONE"));
    }

    @Test
    void getAllProgressByCodelabs_asStudent_returns403() throws Exception {
        mockMvc.perform(get("/progress/codelab/{id}", 1L).with(studentToken("kc-anna")))
               .andExpect(status().isForbidden());
    }

    // ---------- GET /progress/class/{id} ----------

    @Test
    void getAllProgressBySchoolClass_returnsTheProgressOfStudentsStillInTheClass() throws Exception {
        SchoolClass java = persistClass("Java");
        User anna = persistUser("kc-anna");
        ClassEnrollment annaInJava = enroll(anna, java, null);
        progress(annaInJava, helloWorld, CodelabProgressStatusEnum.DONE);
        progress(annaInJava, fizzBuzz, CodelabProgressStatusEnum.NOT_STARTED);
        progress(enroll(persistUser("kc-left"), java, TODAY.minusDays(1)), helloWorld, CodelabProgressStatusEnum.DONE);
        progress(enroll(persistUser("kc-bob"), persistClass(".NET"), null), helloWorld, CodelabProgressStatusEnum.DONE);
        flushAndClear();

        mockMvc.perform(get("/progress/class/{id}", java.getId()).with(coachToken("kc-coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$", hasSize(2)))
               .andExpect(jsonPath("$[*].studentId", everyItem(is(anna.getId().intValue()))))
               .andExpect(jsonPath("$[*].classId", everyItem(is(java.getId().intValue()))));
    }

    @Test
    void getAllProgressBySchoolClass_unknownClass_returnsEmptyArray() throws Exception {
        mockMvc.perform(get("/progress/class/{id}", 999_999L).with(coachToken("kc-coach")))
               .andExpect(status().isOk())
               .andExpect(content().json("[]"));
    }

    @Test
    void getAllProgressBySchoolClass_asStudent_returns403() throws Exception {
        mockMvc.perform(get("/progress/class/{id}", 1L).with(studentToken("kc-anna")))
               .andExpect(status().isForbidden());
    }

    @Test
    void getAllProgressBySchoolClass_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/progress/class/{id}", 1L))
               .andExpect(status().isUnauthorized());
    }

    // ---------- whole flow: enrolling creates the progress ----------

    @Test
    void enrollingInAClass_createsANotStartedProgressForEveryCodelabOfTheClass() throws Exception {
        persistUser("kc-anna");
        SchoolClass java = persistClass("Java", TODAY.plusDays(30));
        Course basics = persist(new Course("Basics"));
        persist(new SchoolClassCourse(java, basics, 1L));
        persist(new CourseModule(basics, helloWorld.getSubModule().getModule(), 1L));
        flushAndClear();

        mockMvc.perform(post("/class-enrollments").with(studentToken("kc-anna"))
                                                  .contentType(MediaType.APPLICATION_JSON)
                                                  .content("{\"classId\": " + java.getId() + "}"))
               .andExpect(status().isCreated());
        flushAndClear();

        List<CodelabProgress> created = entityManager
                .createQuery("select p from CodelabProgress p where p.classEnrollment.student.keycloakId = 'kc-anna'",
                             CodelabProgress.class)
                .getResultList();
        assertThat(created).extracting(p -> p.getCodelab().getName())
                           .containsExactlyInAnyOrder("Hello world", "FizzBuzz");
        assertThat(created).allSatisfy(p -> {
            assertThat(p.getStatus()).isEqualTo(CodelabProgressStatusEnum.NOT_STARTED);
            assertThat(p.getUpdatedAt()).isEqualTo(NOW);
            assertThat(p.getClassEnrollment().getSchoolClass().getId()).isEqualTo(java.getId());
        });

        mockMvc.perform(get("/progress/student/mine").with(studentToken("kc-anna")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$", hasSize(2)))
               .andExpect(jsonPath("$[*].status", everyItem(is("NOT_STARTED"))));
    }

    // ---------- helpers ----------

    private RequestPostProcessor studentToken(String keycloakId) {
        return jwt().jwt(token -> token.subject(keycloakId))
                    .authorities(new SimpleGrantedAuthority("student"));
    }

    private RequestPostProcessor coachToken(String keycloakId) {
        return jwt().jwt(token -> token.subject(keycloakId))
                    .authorities(new SimpleGrantedAuthority("coach"));
    }

    private String statusBody(String status) {
        return "{\"statusEnum\": \"" + status + "\"}";
    }

    private <T> T persist(T entity) {
        entityManager.persist(entity);
        return entity;
    }

    private User persistUser(String keycloakId) {
        return persist(new User(keycloakId, keycloakId + "@example.com", keycloakId));
    }

    private SchoolClass persistClass(String name, User... coaches) {
        return persist(new SchoolClass(name, TODAY.minusDays(30), TODAY.plusMonths(6), new HashSet<>(Set.of(coaches))));
    }

    private SchoolClass persistClass(String name, LocalDate start) {
        return persist(new SchoolClass(name, start, start.plusMonths(6), new HashSet<>()));
    }

    private ClassEnrollment enroll(User student, SchoolClass schoolClass, LocalDate leftAt) {
        return persist(new ClassEnrollment(student, schoolClass, TODAY.minusDays(30), leftAt));
    }

    private CodelabProgress progress(ClassEnrollment enrollment, Codelab codelab, CodelabProgressStatusEnum status) {
        return persist(new CodelabProgress(enrollment, codelab, status, LAST_WEEK));
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
