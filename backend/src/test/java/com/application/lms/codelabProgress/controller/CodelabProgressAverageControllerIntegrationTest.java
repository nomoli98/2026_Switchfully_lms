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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import static com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum.BUSY;
import static com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum.DONE;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Class "Java" (coach kc-coach), 4 codelabs:
 * <pre>
 *  Backend  -> Basics  -> Variables (Hello world, FizzBuzz), Loops (While)
 *  Frontend -> Angular -> Components (Counter)
 * </pre>
 * Anna has done 3 of them (75%), Bob 1 (25%), Carl did everything but left the class.
 * Class ".NET" (coach kc-other) has 1 codelab, done by Dora.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CodelabProgressAverageControllerIntegrationTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 9);
    private static final LocalDateTime LAST_WEEK = LocalDateTime.of(2026, 12, 2, 10, 0);
    private static final String COACH_URL = "/progress/average/coach";
    private static final String CLASS_URL = "/progress/average/classes/{classId}";
    private static final String STUDENT_URL = "/progress/average/classes/{classId}/students/{studentId}";
    private static final String ME_URL = "/progress/average/me";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    private SchoolClass java;
    private SchoolClass dotnet;
    private Course backend;
    private Course frontend;
    private LearningModule basics;
    private LearningModule angular;
    private User anna;
    private User bob;
    private User dora;

    @BeforeEach
    void setUp() {
        User coach = persistUser("kc-coach");
        User otherCoach = persistUser("kc-other");

        basics = persist(new LearningModule("Basics"));
        SubModule variables = persist(new SubModule("Variables", basics, 1L));
        SubModule loops = persist(new SubModule("Loops", basics, 2L));
        Codelab helloWorld = persist(new Codelab("Hello world", variables, 1L));
        Codelab fizzBuzz = persist(new Codelab("FizzBuzz", variables, 2L));
        Codelab whileLoop = persist(new Codelab("While", loops, 1L));
        angular = persist(new LearningModule("Angular"));
        SubModule components = persist(new SubModule("Components", angular, 1L));
        Codelab counter = persist(new Codelab("Counter", components, 1L));

        backend = persist(new Course("Backend"));
        frontend = persist(new Course("Frontend"));
        persist(new CourseModule(backend, basics, 1L));
        persist(new CourseModule(frontend, angular, 1L));

        java = persistClass("Java", coach);
        persist(new SchoolClassCourse(java, backend, 1L));
        persist(new SchoolClassCourse(java, frontend, 2L));

        anna = persistUser("kc-anna");
        bob = persistUser("kc-bob");
        User carl = persistUser("kc-carl");
        ClassEnrollment annaInJava = enroll(anna, java, null);
        progress(annaInJava, helloWorld, DONE);
        progress(annaInJava, fizzBuzz, DONE);
        progress(annaInJava, whileLoop, BUSY);
        progress(annaInJava, counter, DONE);
        ClassEnrollment bobInJava = enroll(bob, java, null);
        progress(bobInJava, helloWorld, DONE);
        ClassEnrollment carlInJava = enroll(carl, java, TODAY.minusDays(1));
        for (Codelab codelab : new Codelab[]{helloWorld, fizzBuzz, whileLoop, counter}) {
            progress(carlInJava, codelab, DONE);
        }

        LearningModule csharpBasics = persist(new LearningModule("C# basics"));
        SubModule syntax = persist(new SubModule("Syntax", csharpBasics, 1L));
        Codelab helloCsharp = persist(new Codelab("Hello C#", syntax, 1L));
        Course csharp = persist(new Course("C#"));
        persist(new CourseModule(csharp, csharpBasics, 1L));
        dotnet = persistClass(".NET", otherCoach);
        persist(new SchoolClassCourse(dotnet, csharp, 1L));
        dora = persistUser("kc-dora");
        progress(enroll(dora, dotnet, null), helloCsharp, DONE);

        flushAndClear();
    }

    // ---------- GET /progress/average/classes/{classId} ----------

    @Test
    void getClassProgress_returnsEveryCurrentStudentWithTheirPercentage() throws Exception {
        mockMvc.perform(get(CLASS_URL, java.getId()).with(coachToken("kc-coach")))
               .andExpect(status().isOk())
               .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
               .andExpect(jsonPath("$.classId").value(java.getId()))
               .andExpect(jsonPath("$.className").value("Java"))
               .andExpect(jsonPath("$.averagePercentage").value(50))
               .andExpect(jsonPath("$.students", hasSize(2)))
               .andExpect(jsonPath("$.students[0].studentId").value(anna.getId()))
               .andExpect(jsonPath("$.students[0].displayName").value("kc-anna"))
               .andExpect(jsonPath("$.students[0].percentage").value(75))
               .andExpect(jsonPath("$.students[1].studentId").value(bob.getId()))
               .andExpect(jsonPath("$.students[1].percentage").value(25));
    }

    @Test
    void getClassProgress_unknownClass_returns404() throws Exception {
        mockMvc.perform(get(CLASS_URL, 999_999L).with(coachToken("kc-coach")))
               .andExpect(status().isNotFound())
               .andExpect(jsonPath("$.detail").value("No class was found for id: 999999"));
    }

    @Test
    void getClassProgress_asStudent_returns403() throws Exception {
        mockMvc.perform(get(CLASS_URL, java.getId()).with(studentToken("kc-anna")))
               .andExpect(status().isForbidden());
    }

    @Test
    void getClassProgress_withoutToken_returns401() throws Exception {
        mockMvc.perform(get(CLASS_URL, java.getId()))
               .andExpect(status().isUnauthorized());
    }

    // ---------- GET /progress/average/coach ----------

    @Test
    void getProgressOfMyClasses_returnsOnlyTheClassesOfTheLoggedInCoach() throws Exception {
        mockMvc.perform(get(COACH_URL).with(coachToken("kc-coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$", hasSize(1)))
               .andExpect(jsonPath("$[0].className").value("Java"))
               .andExpect(jsonPath("$[0].averagePercentage").value(50))
               .andExpect(jsonPath("$[0].students", hasSize(2)));

        mockMvc.perform(get(COACH_URL).with(coachToken("kc-other")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$", hasSize(1)))
               .andExpect(jsonPath("$[0].className").value(".NET"))
               .andExpect(jsonPath("$[0].students[0].studentId").value(dora.getId()))
               .andExpect(jsonPath("$[0].students[0].percentage").value(100));
    }

    @Test
    void getProgressOfMyClasses_coachWithoutClasses_returnsEmptyArray() throws Exception {
        persistUser("kc-new-coach");
        flushAndClear();

        mockMvc.perform(get(COACH_URL).with(coachToken("kc-new-coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void getProgressOfMyClasses_asStudent_returns403() throws Exception {
        mockMvc.perform(get(COACH_URL).with(studentToken("kc-anna")))
               .andExpect(status().isForbidden());
    }

    // ---------- GET /progress/average/classes/{classId}/students/{studentId} ----------

    @Test
    void getStudentProgress_returnsThePercentageOfEveryLevel() throws Exception {
        mockMvc.perform(get(STUDENT_URL, java.getId(), anna.getId()).with(coachToken("kc-coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.studentId").value(anna.getId()))
               .andExpect(jsonPath("$.classId").value(java.getId()))
               .andExpect(jsonPath("$.done").value(3))
               .andExpect(jsonPath("$.total").value(4))
               .andExpect(jsonPath("$.percentage").value(75))
               .andExpect(jsonPath("$.courses", hasSize(2)))
               .andExpect(jsonPath("$.courses[0].id").value(backend.getId()))
               .andExpect(jsonPath("$.courses[0].name").value("Backend"))
               .andExpect(jsonPath("$.courses[0].done").value(2))
               .andExpect(jsonPath("$.courses[0].total").value(3))
               .andExpect(jsonPath("$.courses[0].percentage").value(67))
               .andExpect(jsonPath("$.courses[1].name").value("Frontend"))
               .andExpect(jsonPath("$.courses[1].percentage").value(100))
               .andExpect(jsonPath("$.modules", hasSize(2)))
               .andExpect(jsonPath("$.modules[0].name").value("Basics"))
               .andExpect(jsonPath("$.modules[0].courseId").value(backend.getId()))
               .andExpect(jsonPath("$.modules[0].percentage").value(67))
               .andExpect(jsonPath("$.modules[1].name").value("Angular"))
               .andExpect(jsonPath("$.modules[1].courseId").value(frontend.getId()))
               .andExpect(jsonPath("$.subModules", hasSize(3)))
               .andExpect(jsonPath("$.subModules[0].name").value("Variables"))
               .andExpect(jsonPath("$.subModules[0].moduleId").value(basics.getId()))
               .andExpect(jsonPath("$.subModules[0].percentage").value(100))
               .andExpect(jsonPath("$.subModules[1].name").value("Loops"))
               .andExpect(jsonPath("$.subModules[1].percentage").value(0))
               .andExpect(jsonPath("$.subModules[2].name").value("Components"))
               .andExpect(jsonPath("$.subModules[2].moduleId").value(angular.getId()));
    }

    @Test
    void getStudentProgress_studentWithoutProgress_is0Everywhere() throws Exception {
        User eve = persistUser("kc-eve");
        enroll(eve, java, null);
        flushAndClear();

        mockMvc.perform(get(STUDENT_URL, java.getId(), eve.getId()).with(coachToken("kc-coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.done").value(0))
               .andExpect(jsonPath("$.total").value(4))
               .andExpect(jsonPath("$.percentage").value(0))
               .andExpect(jsonPath("$.courses[*].percentage", everyItem(is(0))))
               .andExpect(jsonPath("$.modules[*].percentage", everyItem(is(0))))
               .andExpect(jsonPath("$.subModules[*].percentage", everyItem(is(0))));
    }

    @Test
    void getStudentProgress_asStudent_returns403() throws Exception {
        mockMvc.perform(get(STUDENT_URL, java.getId(), anna.getId()).with(studentToken("kc-anna")))
               .andExpect(status().isForbidden());
    }

    // ---------- GET /progress/average/me ----------

    @Test
    void getMyProgress_returnsTheProgressOfTheLoggedInStudentInTheirCurrentClass() throws Exception {
        mockMvc.perform(get(ME_URL).with(studentToken("kc-bob")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.studentId").value(bob.getId()))
               .andExpect(jsonPath("$.classId").value(java.getId()))
               .andExpect(jsonPath("$.done").value(1))
               .andExpect(jsonPath("$.percentage").value(25))
               .andExpect(jsonPath("$.subModules[0].name").value("Variables"))
               .andExpect(jsonPath("$.subModules[0].done").value(1))
               .andExpect(jsonPath("$.subModules[0].total").value(2));
    }

    @Test
    void getMyProgress_studentWithoutCurrentClass_returns404() throws Exception {
        mockMvc.perform(get(ME_URL).with(studentToken("kc-carl")))
               .andExpect(status().isNotFound())
               .andExpect(jsonPath("$.detail").value("No current class enrollment was found for student: kc-carl"));
    }

    @Test
    void getMyProgress_asCoach_returns403() throws Exception {
        mockMvc.perform(get(ME_URL).with(coachToken("kc-coach")))
               .andExpect(status().isForbidden());
    }

    @Test
    void getMyProgress_withoutToken_returns401() throws Exception {
        mockMvc.perform(get(ME_URL))
               .andExpect(status().isUnauthorized());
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
