package com.application.lms.codelabComment.controller;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.codelab.domain.Codelab;
import com.application.lms.codelabComment.domain.CodelabComment;
import com.application.lms.codelabComment.repository.CodelabCommentRepository;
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

import java.time.*;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CodelabCommentControllerIntegrationTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 11);
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 11, 10, 0);

    private static final String MY_COMMENTS_URL = "/codelabs/{codelabId}/comments/me";
    private static final String COACH_COMMENTS_URL = "/codelabs/{codelabId}/comments";
    private static final String COACH_REPLY_URL = "/codelabs/{codelabId}/comments/enrollments/{enrollmentId}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private CodelabCommentRepository codelabCommentRepository;

    @TestBean
    private Clock clock;

    static Clock clock() {
        return Clock.fixed(Instant.parse("2026-12-11T10:00:30Z"), ZoneOffset.UTC);
    }

    // ---------- POST /codelabs/{codelabId}/comments/me ----------

    @Test
    void addMyComment_asEnrolledStudent_createsUnreadCommentInOwnThread() throws Exception {
        User student = persistUser("kc-student");
        SchoolClass java = persistClass("Java", Set.of());
        ClassEnrollment enrollment = enroll(student, java);
        Codelab helloWorld = persistCodelab("Hello world");
        flushAndClear();

        mockMvc.perform(post(MY_COMMENTS_URL, helloWorld.getId()).with(studentToken("kc-student"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("  I am stuck on step 3  ")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.codelabId").value(helloWorld.getId()))
                .andExpect(jsonPath("$.enrollmentId").value(enrollment.getId()))
                .andExpect(jsonPath("$.authorName").value("kc-student"))
                .andExpect(jsonPath("$.writtenByStudent").value(true))
                .andExpect(jsonPath("$.content").value("I am stuck on step 3"))
                .andExpect(jsonPath("$.createdAt").value("2026-12-11T10:00:30"))
                .andExpect(jsonPath("$.read").value(false));

        List<CodelabComment> saved = codelabCommentRepository.findAll();
        assertThat(saved).hasSize(1);
        assertThat(saved.getFirst().isRead()).isFalse();
    }

    @Test
    void addMyComment_studentWithoutClass_returns404() throws Exception {
        persistUser("kc-student");
        Codelab helloWorld = persistCodelab("Hello world");
        flushAndClear();

        mockMvc.perform(post(MY_COMMENTS_URL, helloWorld.getId()).with(studentToken("kc-student"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Hello")))
                .andExpect(status().isNotFound());
    }

    @Test
    void addMyComment_unknownCodelab_returns404() throws Exception {
        User student = persistUser("kc-student");
        enroll(student, persistClass("Java", Set.of()));
        flushAndClear();

        mockMvc.perform(post(MY_COMMENTS_URL, 999_999L).with(studentToken("kc-student"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Hello")))
                .andExpect(status().isNotFound());
    }

    @Test
    void addMyComment_blankContent_returns400() throws Exception {
        mockMvc.perform(post(MY_COMMENTS_URL, 1L).with(studentToken("kc-student"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("   ")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void addMyComment_tooLongContent_returns400() throws Exception {
        mockMvc.perform(post(MY_COMMENTS_URL, 1L).with(studentToken("kc-student"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("a".repeat(2001))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void addMyComment_asCoach_returns403() throws Exception {
        mockMvc.perform(post(MY_COMMENTS_URL, 1L).with(coachToken("kc-coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Hello")))
                .andExpect(status().isForbidden());
    }

    // ---------- GET /codelabs/{codelabId}/comments/me ----------

    @Test
    void getMyComments_returnsOnlyOwnThreadOldestFirstIncludingCoachReplies() throws Exception {
        User coach = persistUser("kc-coach");
        User student = persistUser("kc-student");
        User classmate = persistUser("kc-classmate");
        SchoolClass java = persistClass("Java", Set.of(coach));
        ClassEnrollment enrollment = enroll(student, java);
        ClassEnrollment classmateEnrollment = enroll(classmate, java);
        Codelab helloWorld = persistCodelab("Hello world");
        Codelab fizzBuzz = persistCodelab("FizzBuzz");
        persistComment(helloWorld, enrollment, coach, "Try a loop", NOW.minusMinutes(5));
        persistComment(helloWorld, enrollment, student, "Help", NOW.minusMinutes(10));
        persistComment(helloWorld, classmateEnrollment, classmate, "Not yours", NOW);
        persistComment(fizzBuzz, enrollment, student, "Other codelab", NOW);
        flushAndClear();

        mockMvc.perform(get(MY_COMMENTS_URL, helloWorld.getId()).with(studentToken("kc-student")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].content", contains("Help", "Try a loop")))
                .andExpect(jsonPath("$[*].writtenByStudent", contains(true, false)));
    }

    @Test
    void getMyComments_studentWithSeveralEnrollments_returnsCommentsOfAllOwnEnrollments() throws Exception {
        User student = persistUser("kc-student");
        ClassEnrollment oldEnrollment = enroll(student, persistClass("Java", Set.of()));
        oldEnrollment.leave(TODAY);
        ClassEnrollment currentEnrollment = enroll(student, persistClass("Angular", Set.of()));
        Codelab helloWorld = persistCodelab("Hello world");
        persistComment(helloWorld, currentEnrollment, student, "From my current class", NOW);
        persistComment(helloWorld, oldEnrollment, student, "From my old class", NOW.minusMinutes(10));
        flushAndClear();

        mockMvc.perform(get(MY_COMMENTS_URL, helloWorld.getId()).with(studentToken("kc-student")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].content", contains("From my old class", "From my current class")))
                .andExpect(jsonPath("$[*].enrollmentId", contains(oldEnrollment.getId().intValue(),
                        currentEnrollment.getId().intValue())));
    }

    @Test
    void getMyComments_studentWithoutClass_returnsEmptyArray() throws Exception {
        persistUser("kc-student");
        Codelab helloWorld = persistCodelab("Hello world");
        flushAndClear();

        mockMvc.perform(get(MY_COMMENTS_URL, helloWorld.getId()).with(studentToken("kc-student")))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void getMyComments_unknownCodelab_returns404() throws Exception {
        mockMvc.perform(get(MY_COMMENTS_URL, 999_999L).with(studentToken("kc-student")))
                .andExpect(status().isNotFound());
    }

    // ---------- GET /codelabs/{codelabId}/comments ----------

    @Test
    void getCommentsForCoach_returnsThreadsOfOwnClassesOnly() throws Exception {
        User coach = persistUser("kc-coach");
        User otherCoach = persistUser("kc-other-coach");
        User student = persistUser("kc-student");
        User stranger = persistUser("kc-stranger");
        ClassEnrollment enrollment = enroll(student, persistClass("Java", Set.of(coach)));
        ClassEnrollment strangerEnrollment = enroll(stranger, persistClass(".NET", Set.of(otherCoach)));
        Codelab helloWorld = persistCodelab("Hello world");
        persistComment(helloWorld, enrollment, student, "Help", NOW);
        persistComment(helloWorld, strangerEnrollment, stranger, "Other class", NOW);
        flushAndClear();

        mockMvc.perform(get(COACH_COMMENTS_URL, helloWorld.getId()).with(coachToken("kc-coach")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].content").value("Help"))
                .andExpect(jsonPath("$[0].enrollmentId").value(enrollment.getId()))
                .andExpect(jsonPath("$[0].studentName").value("kc-student"));
    }

    @Test
    void getCommentsForCoach_asStudent_returns403() throws Exception {
        mockMvc.perform(get(COACH_COMMENTS_URL, 1L).with(studentToken("kc-student")))
                .andExpect(status().isForbidden());
    }

    // ---------- POST /codelabs/{codelabId}/comments/enrollments/{enrollmentId} ----------

    @Test
    void replyToStudent_asCoachOfTheClass_addsReplyToTheThread() throws Exception {
        User coach = persistUser("kc-coach");
        User student = persistUser("kc-student");
        ClassEnrollment enrollment = enroll(student, persistClass("Java", Set.of(coach)));
        Codelab helloWorld = persistCodelab("Hello world");
        flushAndClear();

        mockMvc.perform(post(COACH_REPLY_URL, helloWorld.getId(), enrollment.getId())
                        .with(coachToken("kc-coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Try a loop")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.enrollmentId").value(enrollment.getId()))
                .andExpect(jsonPath("$.studentName").value("kc-student"))
                .andExpect(jsonPath("$.authorName").value("kc-coach"))
                .andExpect(jsonPath("$.writtenByStudent").value(false))
                .andExpect(jsonPath("$.content").value("Try a loop"));
    }

    @Test
    void replyToStudent_coachOfAnotherClass_returns403() throws Exception {
        persistUser("kc-coach");
        User otherCoach = persistUser("kc-other-coach");
        User student = persistUser("kc-student");
        ClassEnrollment enrollment = enroll(student, persistClass("Java", Set.of(otherCoach)));
        Codelab helloWorld = persistCodelab("Hello world");
        flushAndClear();

        mockMvc.perform(post(COACH_REPLY_URL, helloWorld.getId(), enrollment.getId())
                        .with(coachToken("kc-coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Try a loop")))
                .andExpect(status().isForbidden());

        assertThat(codelabCommentRepository.findAll()).isEmpty();
    }

    @Test
    void replyToStudent_unknownEnrollment_returns404() throws Exception {
        persistUser("kc-coach");
        Codelab helloWorld = persistCodelab("Hello world");
        flushAndClear();

        mockMvc.perform(post(COACH_REPLY_URL, helloWorld.getId(), 999_999L)
                        .with(coachToken("kc-coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Try a loop")))
                .andExpect(status().isNotFound());
    }

    @Test
    void replyToStudent_asStudent_returns403() throws Exception {
        mockMvc.perform(post(COACH_REPLY_URL, 1L, 1L).with(studentToken("kc-student"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Hello")))
                .andExpect(status().isForbidden());
    }

    // ---------- helpers ----------

    private String body(String content) {
        return "{\"content\": \"" + content + "\"}";
    }

    private RequestPostProcessor studentToken(String keycloakId) {
        return jwt().jwt(token -> token.subject(keycloakId))
                .authorities(new SimpleGrantedAuthority("student"));
    }

    private RequestPostProcessor coachToken(String keycloakId) {
        return jwt().jwt(token -> token.subject(keycloakId))
                .authorities(new SimpleGrantedAuthority("coach"));
    }

    private User persistUser(String keycloakId) {
        User user = new User(keycloakId, keycloakId + "@example.com", keycloakId);
        entityManager.persist(user);
        return user;
    }

    private SchoolClass persistClass(String name, Set<User> coaches) {
        SchoolClass schoolClass = new SchoolClass(name,
                TODAY.minusDays(10),
                TODAY.plusMonths(6),
                new HashSet<>(coaches));
        entityManager.persist(schoolClass);
        return schoolClass;
    }

    private ClassEnrollment enroll(User student, SchoolClass schoolClass) {
        ClassEnrollment enrollment = new ClassEnrollment(student, schoolClass, TODAY.minusDays(20), null);
        entityManager.persist(enrollment);
        return enrollment;
    }

    private Codelab persistCodelab(String name) {
        Codelab codelab = new Codelab(name, null, null);
        entityManager.persist(codelab);
        return codelab;
    }

    private void persistComment(Codelab codelab, ClassEnrollment enrollment, User author, String content,
                                LocalDateTime createdAt) {
        entityManager.persist(new CodelabComment(codelab, enrollment, author, content, createdAt));
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}