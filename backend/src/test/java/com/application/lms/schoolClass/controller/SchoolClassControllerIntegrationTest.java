package com.application.lms.schoolClass.controller;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.course.domain.Course;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClassCourse.domain.SchoolClassCourse;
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
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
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
class SchoolClassControllerIntegrationTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 3);
    private static final String CREATE_BODY = """
            {
              "name": "Java Bootcamp 2027",
              "startDate": "2027-01-04",
              "endDate": "2027-06-30"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @TestBean
    private Clock clock;

    static Clock clock() {
        return Clock.fixed(Instant.parse("2026-12-03T10:00:00Z"), ZoneOffset.UTC);
    }

    @Test
    void getMyClasses_asCoach_returnsSummaryOfTheirClass() throws Exception {
        User coach = persistUser("kc-coach");
        User coCoach = persistUser("kc-co-coach");
        SchoolClass schoolClass = persistClass("Java Fall 2026", LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 31),
                                               Set.of(coach, coCoach), Set.of(persistCourse("Java"), persistCourse("Angular"), persistCourse("SQL")));
        enroll("kc-s1", schoolClass, null);
        enroll("kc-s2", schoolClass, null);
        enroll("kc-left", schoolClass, LocalDate.of(2026, 10, 1));
        flushAndClear();

        mockMvc.perform(get("/classes/mine").with(coachToken("kc-coach")))
               .andExpect(status().isOk())
               .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
               .andExpect(jsonPath("$", hasSize(1)))
               .andExpect(jsonPath("$[0].id").value(schoolClass.getId()))
               .andExpect(jsonPath("$[0].name").value("Java Fall 2026"))
               .andExpect(jsonPath("$[0].startDate").value("2026-09-01"))
               .andExpect(jsonPath("$[0].endDate").value("2027-01-31"))
               .andExpect(jsonPath("$[0].studentCount").value(2))
               .andExpect(jsonPath("$[0].courseCount").value(3))
               .andExpect(jsonPath("$[0].coachCount").value(2))
               .andExpect(jsonPath("$[0].status").value("ACTIVE"));
    }

    @Test
    void getMyClasses_asCoach_doesNotReturnClassesOfOtherCoaches() throws Exception {
        User coach = persistUser("kc-coach");
        User other = persistUser("kc-other");
        persistClass("Mine", TODAY.minusMonths(1), TODAY.plusMonths(1), Set.of(coach), Set.of());
        persistClass("Shared", TODAY.minusMonths(1), TODAY.plusMonths(1), Set.of(coach, other), Set.of());
        persistClass("Not mine", TODAY.minusMonths(1), TODAY.plusMonths(1), Set.of(other), Set.of());
        flushAndClear();

        mockMvc.perform(get("/classes/mine").with(coachToken("kc-coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[*].name", containsInAnyOrder("Mine", "Shared")));
    }

    @Test
    void getMyClasses_marksEachClassAsPastActiveOrFuture() throws Exception {
        User coach = persistUser("kc-coach");
        persistClass("Ended yesterday", TODAY.minusMonths(6), TODAY.minusDays(1), Set.of(coach), Set.of());
        persistClass("Ends today", TODAY.minusMonths(6), TODAY, Set.of(coach), Set.of());
        persistClass("Starts today", TODAY, TODAY.plusMonths(6), Set.of(coach), Set.of());
        persistClass("Starts tomorrow", TODAY.plusDays(1), TODAY.plusMonths(6), Set.of(coach), Set.of());
        flushAndClear();

        mockMvc.perform(get("/classes/mine").with(coachToken("kc-coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[?(@.name == 'Ended yesterday')].status").value("PAST"))
               .andExpect(jsonPath("$[?(@.name == 'Ends today')].status").value("ACTIVE"))
               .andExpect(jsonPath("$[?(@.name == 'Starts today')].status").value("ACTIVE"))
               .andExpect(jsonPath("$[?(@.name == 'Starts tomorrow')].status").value("FUTURE"));
    }

    @Test
    void getMyClasses_coachWithoutClasses_returnsEmptyArray() throws Exception {
        persistUser("kc-coach");
        flushAndClear();

        mockMvc.perform(get("/classes/mine").with(coachToken("kc-coach")))
               .andExpect(status().isOk())
               .andExpect(content().json("[]"));
    }

    @Test
    void getMyClasses_coachNotInDatabase_returns404() throws Exception {
        mockMvc.perform(get("/classes/mine").with(coachToken("kc-ghost")))
               .andExpect(status().isNotFound())
               .andExpect(jsonPath("$.detail").value("No coach was found for id: kc-ghost"));
    }

    @Test
    void getMyClasses_asStudent_returns403() throws Exception {
        persistUser("kc-student");
        flushAndClear();

        mockMvc.perform(get("/classes/mine")
                                .with(jwt().jwt(token -> token.subject("kc-student"))
                                           .authorities(new SimpleGrantedAuthority("student"))))
               .andExpect(status().isForbidden());
    }

    @Test
    void getFutureClasses_asStudent_returnsOnlyClassesThatHaveNotStartedYet() throws Exception {
        persistClass("Started yesterday", TODAY.minusDays(1), TODAY.plusMonths(6), Set.of(), Set.of());
        persistClass("Starts today", TODAY, TODAY.plusMonths(6), Set.of(), Set.of());
        persistClass("Starts tomorrow", TODAY.plusDays(1), TODAY.plusMonths(6), Set.of(), Set.of());
        persistClass("Starts next month", TODAY.plusMonths(1), TODAY.plusMonths(7), Set.of(), Set.of());
        flushAndClear();

        mockMvc.perform(get("/classes/future")
                                .with(jwt().jwt(token -> token.subject("kc-student"))
                                           .authorities(new SimpleGrantedAuthority("student"))))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[*].name", containsInAnyOrder("Starts tomorrow", "Starts next month")));
    }

    @Test
    void getFutureClasses_asCoach_returns403() throws Exception {
        mockMvc.perform(get("/classes/future").with(coachToken("kc-coach")))
               .andExpect(status().isForbidden());
    }

    @Test
    void getMyClasses_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/classes/mine"))
               .andExpect(status().isUnauthorized());
    }

    @Test
    void createClass_asCoach_returns201WithTheNewClass() throws Exception {
        persistUser("kc-coach");
        flushAndClear();

        mockMvc.perform(post("/classes")
                                .with(coachToken("kc-coach"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(CREATE_BODY))
               .andExpect(status().isCreated())
               .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
               .andExpect(jsonPath("$.id").isNumber())
               .andExpect(jsonPath("$.name").value("Java Bootcamp 2027"))
               .andExpect(jsonPath("$.startDate").value("2027-01-04"))
               .andExpect(jsonPath("$.endDate").value("2027-06-30"))
               .andExpect(jsonPath("$.coaches", hasSize(1)))
               .andExpect(jsonPath("$.coaches[0].email").value("kc-coach@example.com"))
               .andExpect(jsonPath("$.courses").doesNotExist());
    }

    @Test
    void createClass_asCoach_newClassShowsUpInTheirClasses() throws Exception {
        persistUser("kc-coach");
        flushAndClear();

        mockMvc.perform(post("/classes")
                                .with(coachToken("kc-coach"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(CREATE_BODY))
               .andExpect(status().isCreated());
        flushAndClear();

        mockMvc.perform(get("/classes/mine").with(coachToken("kc-coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$", hasSize(1)))
               .andExpect(jsonPath("$[0].name").value("Java Bootcamp 2027"))
               .andExpect(jsonPath("$[0].coachCount").value(1))
               .andExpect(jsonPath("$[0].courseCount").value(0))
               .andExpect(jsonPath("$[0].studentCount").value(0))
               .andExpect(jsonPath("$[0].status").value("FUTURE"));
    }

    @Test
    void createClass_coachNotInDatabase_returns404AndCreatesNothing() throws Exception {
        mockMvc.perform(post("/classes")
                                .with(coachToken("kc-ghost"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(CREATE_BODY))
               .andExpect(status().isNotFound())
               .andExpect(jsonPath("$.detail").value("No coach was found for id: kc-ghost"));

        assertThat(countClasses()).isZero();
    }

    @Test
    void createClass_asStudent_returns403AndCreatesNothing() throws Exception {
        persistUser("kc-student");
        flushAndClear();

        mockMvc.perform(post("/classes")
                                .with(jwt().jwt(token -> token.subject("kc-student"))
                                           .authorities(new SimpleGrantedAuthority("student")))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(CREATE_BODY))
               .andExpect(status().isForbidden());

        assertThat(countClasses()).isZero();
    }

    @Test
    void createClass_withoutToken_returns401() throws Exception {
        mockMvc.perform(post("/classes")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(CREATE_BODY))
               .andExpect(status().isUnauthorized());
    }

    @Test
    void createClass_withMalformedJson_returns400() throws Exception {
        persistUser("kc-coach");
        flushAndClear();

        mockMvc.perform(post("/classes")
                                .with(coachToken("kc-coach"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{ not json"))
               .andExpect(status().isBadRequest());

        assertThat(countClasses()).isZero();
    }

    @Test
    void getClassOverview_asCoach_returnsClassWithCoachesAndActiveStudents() throws Exception {
        User coach = persistUser("kc-coach");
        SchoolClass java = persistClass("Java 2026", TODAY.minusMonths(1), TODAY.plusMonths(5), Set.of(coach), Set.of());
        enroll("kc-anna", java, null);
        enroll("kc-bob", java, null);
        flushAndClear();

        mockMvc.perform(get("/classes/{id}/overview", java.getId()).with(coachToken("kc-coach")))
               .andExpect(status().isOk())
               .andExpect(content().contentType(MediaType.APPLICATION_JSON))
               .andExpect(jsonPath("$.id").value(java.getId()))
               .andExpect(jsonPath("$.name").value("Java 2026"))
               .andExpect(jsonPath("$.startDate").value("2026-11-03"))
               .andExpect(jsonPath("$.endDate").value("2027-05-03"))
               .andExpect(jsonPath("$.coaches[*].displayName", containsInAnyOrder("kc-coach")))
               .andExpect(jsonPath("$.students[*].displayName", containsInAnyOrder("kc-anna", "kc-bob")))
               .andExpect(jsonPath("$.students[*].email", containsInAnyOrder("kc-anna@example.com",
                                                                             "kc-bob@example.com")));
    }

    @Test
    void getClassOverview_asStudent_returns200() throws Exception {
        SchoolClass java = persistClass("Java 2026", TODAY, TODAY.plusMonths(6), Set.of(), Set.of());
        enroll("kc-student", java, null);
        flushAndClear();

        mockMvc.perform(get("/classes/{id}/overview", java.getId())
                                .with(jwt().jwt(token -> token.subject("kc-student"))
                                           .authorities(new SimpleGrantedAuthority("student"))))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.students[*].displayName", containsInAnyOrder("kc-student")));
    }

    @Test
    void getClassOverview_doesNotReturnStudentsWhoLeftOrStudentsOfOtherClasses() throws Exception {
        SchoolClass java = persistClass("Java 2026", TODAY, TODAY.plusMonths(6), Set.of(), Set.of());
        SchoolClass dotnet = persistClass(".NET 2026", TODAY, TODAY.plusMonths(6), Set.of(), Set.of());
        enroll("kc-stayed", java, null);
        enroll("kc-left", java, TODAY.minusDays(1));
        enroll("kc-dotnet", dotnet, null);
        flushAndClear();

        mockMvc.perform(get("/classes/{id}/overview", java.getId()).with(coachToken("kc-coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.students", hasSize(1)))
               .andExpect(jsonPath("$.students[0].displayName").value("kc-stayed"));
    }

    @Test
    void getClassOverview_classWithoutStudents_returnsEmptyStudentArray() throws Exception {
        SchoolClass java = persistClass("Java 2026", TODAY, TODAY.plusMonths(6), Set.of(), Set.of());
        flushAndClear();

        mockMvc.perform(get("/classes/{id}/overview", java.getId()).with(coachToken("kc-coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.students", hasSize(0)));
    }

    @Test
    void getClassOverview_unknownClass_returns404() throws Exception {
        mockMvc.perform(get("/classes/{id}/overview", 999_999L).with(coachToken("kc-coach")))
               .andExpect(status().isNotFound())
               .andExpect(jsonPath("$.detail").value("No class was found for id: 999999"));
    }

    @Test
    void getClassOverview_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/classes/{id}/overview", 1L))
               .andExpect(status().isUnauthorized());
    }

    @Test
    void getEnrolledClasses_asStudent_returnsPastActiveAndFutureClassesSortedByStartDate() throws Exception {
        User student = persistUser("kc-student");
        User coach = persistUser("kc-coach");
        SchoolClass past = persistClass("Java 2025", TODAY.minusYears(1), TODAY.minusMonths(6), Set.of(coach), Set.of(persistCourse("Java")));
        SchoolClass active = persistClass("Angular 2026", TODAY.minusMonths(1), TODAY.plusMonths(5), Set.of(coach), Set.of());
        SchoolClass future = persistClass("Spring 2027", TODAY.plusMonths(1), TODAY.plusMonths(7), Set.of(), Set.of());
        enroll(student, future, null);
        enroll(student, past, TODAY.minusMonths(6));
        enroll(student, active, TODAY.minusDays(1));
        flushAndClear();

        mockMvc.perform(get("/classes/enrolled").with(studentToken("kc-student")))
               .andExpect(status().isOk())
               .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
               .andExpect(jsonPath("$", hasSize(3)))
               .andExpect(jsonPath("$[*].name", contains("Java 2025", "Angular 2026", "Spring 2027")))
               .andExpect(jsonPath("$[*].status", contains("PAST", "ACTIVE", "FUTURE")))
               .andExpect(jsonPath("$[0].id").value(past.getId()))
               .andExpect(jsonPath("$[0].courseCount").value(1))
               .andExpect(jsonPath("$[0].coachCount").value(1));
    }

    @Test
    void getEnrolledClasses_leavesOutClassesTheStudentSwitchedAwayFromBeforeTheyStarted() throws Exception {
        User student = persistUser("kc-student");
        SchoolClass abandoned = persistClass("Abandoned", TODAY.plusMonths(1), TODAY.plusMonths(7), Set.of(), Set.of());
        SchoolClass chosen = persistClass("Chosen", TODAY.plusMonths(2), TODAY.plusMonths(8), Set.of(), Set.of());
        enroll(student, abandoned, TODAY);
        enroll(student, chosen, null);
        flushAndClear();

        mockMvc.perform(get("/classes/enrolled").with(studentToken("kc-student")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[*].name", contains("Chosen")));
    }

    @Test
    void getEnrolledClasses_doesNotReturnClassesOfOtherStudents() throws Exception {
        User student = persistUser("kc-student");
        User other = persistUser("kc-other");
        SchoolClass mine = persistClass("Mine", TODAY.minusMonths(1), TODAY.plusMonths(1), Set.of(), Set.of());
        SchoolClass theirs = persistClass("Theirs", TODAY.minusMonths(1), TODAY.plusMonths(1), Set.of(), Set.of());
        enroll(student, mine, null);
        enroll(other, theirs, null);
        flushAndClear();

        mockMvc.perform(get("/classes/enrolled").with(studentToken("kc-student")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[*].name", contains("Mine")));
    }

    @Test
    void getEnrolledClasses_studentWithoutClasses_returnsEmptyArray() throws Exception {
        persistUser("kc-student");
        flushAndClear();

        mockMvc.perform(get("/classes/enrolled").with(studentToken("kc-student")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void getEnrolledClasses_asCoach_returns403() throws Exception {
        mockMvc.perform(get("/classes/enrolled").with(coachToken("kc-coach")))
               .andExpect(status().isForbidden());
    }

    @Test
    void getEnrolledClasses_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/classes/enrolled"))
               .andExpect(status().isUnauthorized());
    }

    private long countClasses() {
        return entityManager.createQuery("select count(c) from SchoolClass c", Long.class).getSingleResult();
    }

    // ---------- GET /classes/all ----------

    @Test
    void getAllClasses_asCoach_returnsEveryClassByStartDateWithCountsAndStatus() throws Exception {
        User coach = persistUser("kc-coach");
        User other = persistUser("kc-other");
        persistClass("Future", TODAY.plusDays(1), TODAY.plusMonths(6), Set.of(other), Set.of());
        persistClass("Past", TODAY.minusMonths(6), TODAY.minusDays(1), Set.of(coach, other),
                     Set.of(persistCourse("Java"), persistCourse("SQL")));
        persistClass("Active", TODAY.minusDays(1), TODAY.plusMonths(1), Set.of(), Set.of());
        flushAndClear();

        mockMvc.perform(get("/classes/all").with(coachToken("kc-coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[*].name", contains("Past", "Active", "Future")))
               .andExpect(jsonPath("$[*].status", contains("PAST", "ACTIVE", "FUTURE")))
               .andExpect(jsonPath("$[*].coachCount", contains(2, 0, 1)))
               .andExpect(jsonPath("$[*].courseCount", contains(2, 0, 0)))
               .andExpect(jsonPath("$[*].studentCount", contains(0, 0, 0)));
    }

    @Test
    void getAllClasses_asStudent_returns403() throws Exception {
        mockMvc.perform(get("/classes/all").with(studentToken("kc-student")))
               .andExpect(status().isForbidden());
    }

    // ---------- GET /classes/{id} ----------

    @Test
    void getClass_asStudent_returnsTheClassWithItsCoaches() throws Exception {
        User coach = persistUser("kc-coach");
        SchoolClass java = persistClass("Java 2026", TODAY, TODAY.plusMonths(6), Set.of(coach), Set.of());
        flushAndClear();

        mockMvc.perform(get("/classes/{id}", java.getId()).with(studentToken("kc-student")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.id").value(java.getId()))
               .andExpect(jsonPath("$.name").value("Java 2026"))
               .andExpect(jsonPath("$.startDate").value(TODAY.toString()))
               .andExpect(jsonPath("$.coaches[*].displayName", contains("kc-coach")));
    }

    @Test
    void getClass_unknownId_returns404() throws Exception {
        mockMvc.perform(get("/classes/{id}", 999_999L).with(coachToken("kc-coach")))
               .andExpect(status().isNotFound());
    }

    // ---------- PUT /classes/{id} ----------

    @Test
    void updateClass_asCoach_renamesTheClassWithTheTrimmedName() throws Exception {
        SchoolClass java = persistClass("Old name", TODAY, TODAY.plusMonths(6), Set.of(), Set.of());
        flushAndClear();

        mockMvc.perform(put("/classes/{id}", java.getId()).with(coachToken("kc-coach"))
                                                          .contentType(MediaType.APPLICATION_JSON)
                                                          .content("""
                                                                  { "name": "  New name  " }
                                                                  """))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.name").value("New name"));

        flushAndClear();
        assertThat(entityManager.find(SchoolClass.class, java.getId()).getName()).isEqualTo("New name");
    }

    @Test
    void updateClass_withBlankName_returns400() throws Exception {
        SchoolClass java = persistClass("Java", TODAY, TODAY.plusMonths(6), Set.of(), Set.of());
        flushAndClear();

        mockMvc.perform(put("/classes/{id}", java.getId()).with(coachToken("kc-coach"))
                                                          .contentType(MediaType.APPLICATION_JSON)
                                                          .content("""
                                                                  { "name": "   " }
                                                                  """))
               .andExpect(status().isBadRequest());
    }

    @Test
    void updateClass_unknownId_returns404() throws Exception {
        mockMvc.perform(put("/classes/{id}", 999_999L).with(coachToken("kc-coach"))
                                                      .contentType(MediaType.APPLICATION_JSON)
                                                      .content("""
                                                              { "name": "Name" }
                                                              """))
               .andExpect(status().isNotFound());
    }

    @Test
    void updateClass_asStudent_returns403AndKeepsTheName() throws Exception {
        SchoolClass java = persistClass("Java", TODAY, TODAY.plusMonths(6), Set.of(), Set.of());
        flushAndClear();

        mockMvc.perform(put("/classes/{id}", java.getId()).with(studentToken("kc-student"))
                                                          .contentType(MediaType.APPLICATION_JSON)
                                                          .content("""
                                                                  { "name": "Hacked" }
                                                                  """))
               .andExpect(status().isForbidden());

        assertThat(entityManager.find(SchoolClass.class, java.getId()).getName()).isEqualTo("Java");
    }

    private RequestPostProcessor coachToken(String keycloakId) {
        return jwt().jwt(token -> token.subject(keycloakId))
                    .authorities(new SimpleGrantedAuthority("coach"));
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

    private Course persistCourse(String name) {
        Course course = new Course(name);
        entityManager.persist(course);
        return course;
    }

    private SchoolClass persistClass(String name, LocalDate start, LocalDate end, Set<User> coaches, Set<Course> courses) {
        SchoolClass schoolClass = new SchoolClass(name, start, end, new HashSet<>(coaches));
        entityManager.persist(schoolClass);
        long position = 1;
        for (Course course : courses) {
            entityManager.persist(new SchoolClassCourse(schoolClass, course, position++));
        }
        return schoolClass;
    }

    private void enroll(String studentKeycloakId, SchoolClass schoolClass, LocalDate leftAt) {
        User student = persistUser(studentKeycloakId);
        entityManager.persist(new ClassEnrollment(student, schoolClass, LocalDate.of(2026, 9, 1), leftAt));
    }

    private void enroll(User student, SchoolClass schoolClass, LocalDate leftAt) {
        entityManager.persist(new ClassEnrollment(student, schoolClass, schoolClass.getStartDate().minusMonths(1), leftAt));
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}