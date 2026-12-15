package com.application.lms.codelabComment.controller;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.codelab.domain.Codelab;
import com.application.lms.codelabComment.domain.CodelabComment;
import com.application.lms.codelabComment.repository.CodelabCommentRepository;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.subModule.domain.SubModule;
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
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CommentNotificationIntegrationTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 11);
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 11, 10, 0);

    private static final String NOTIFICATIONS_URL = "/comment-notifications";
    private static final String MARK_READ_URL = "/codelabs/{codelabId}/comments/enrollments/{enrollmentId}/read";
    private static final String MY_COMMENTS_URL = "/codelabs/{codelabId}/comments/me";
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

    // ---------- GET /comment-notifications ----------

    @Test
    void getNotifications_asCoach_returnsOneEntryPerThreadWithUnreadStudentComments() throws Exception {
        User coach = persistUser("kc-coach");
        User ada = persistUser("kc-ada");
        User bob = persistUser("kc-bob");
        SchoolClass java = persistClass("Java", Set.of(coach));
        ClassEnrollment adaEnrollment = enroll(ada, java);
        ClassEnrollment bobEnrollment = enroll(bob, java);
        Codelab helloWorld = persistCodelab("Hello world");
        Codelab loops = persistCodelab("Loops");
        // CHANGED: only this codelab is in a sub module
        SubModule basics = new SubModule("Basics", null, null);
        entityManager.persist(basics);
        helloWorld.assignTo(basics, 1L);

        persistComment(helloWorld, adaEnrollment, ada, "First question", NOW.minusHours(3));
        persistComment(helloWorld, adaEnrollment, ada, "Second question", NOW.minusHours(1));
        persistComment(loops, bobEnrollment, bob, "Loops are hard", NOW.minusHours(2));
        flushAndClear();

        mockMvc.perform(get(NOTIFICATIONS_URL).with(coachToken("kc-coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$", hasSize(2)))
               .andExpect(jsonPath("$[0].codelabId").value(helloWorld.getId()))
               .andExpect(jsonPath("$[0].codelabName").value("Hello world"))
               .andExpect(jsonPath("$[0].enrollmentId").value(adaEnrollment.getId()))
               .andExpect(jsonPath("$[0].studentName").value("kc-ada"))
               .andExpect(jsonPath("$[0].unreadCount").value(2))
               .andExpect(jsonPath("$[0].latestAuthorName").value("kc-ada"))
               .andExpect(jsonPath("$[0].latestContent").value("Second question"))
               .andExpect(jsonPath("$[0].latestCreatedAt").value("2026-12-11T09:00:00"))
               // CHANGED: the new fields
               .andExpect(jsonPath("$[0].classId").value(java.getId()))
               .andExpect(jsonPath("$[0].studentId").value(ada.getId()))
               .andExpect(jsonPath("$[0].subModuleId").value(basics.getId()))
               .andExpect(jsonPath("$[1].subModuleId").isEmpty())
               .andExpect(jsonPath("$[1].codelabName").value("Loops"))
               .andExpect(jsonPath("$[1].unreadCount").value(1));
    }

    @Test
    void getNotifications_asCoach_ignoresReadComments_coachReplies_andOtherClasses() throws Exception {
        User coach = persistUser("kc-coach");
        User otherCoach = persistUser("kc-other-coach");
        User ada = persistUser("kc-ada");
        User bob = persistUser("kc-bob");
        ClassEnrollment adaEnrollment = enroll(ada, persistClass("Java", Set.of(coach, otherCoach)));
        ClassEnrollment bobEnrollment = enroll(bob, persistClass(".NET", Set.of(otherCoach)));
        Codelab helloWorld = persistCodelab("Hello world");

        persistComment(helloWorld, adaEnrollment, ada, "Already read", NOW.minusHours(2)).markAsRead();
        persistComment(helloWorld, adaEnrollment, otherCoach, "A coach reply", NOW.minusHours(1));
        persistComment(helloWorld, bobEnrollment, bob, "Not my class", NOW);
        flushAndClear();

        mockMvc.perform(get(NOTIFICATIONS_URL).with(coachToken("kc-coach")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void getNotifications_asStudent_returnsUnreadCoachRepliesInAllOwnThreadsIncludingPastClasses() throws Exception {
        User coach = persistUser("kc-coach");
        User ada = persistUser("kc-ada");
        User bob = persistUser("kc-bob");
        ClassEnrollment pastEnrollment = enroll(ada, persistClass("Java", Set.of(coach)));
        pastEnrollment.leave(TODAY.minusDays(5));
        ClassEnrollment adaEnrollment = enroll(ada, persistClass(".NET", Set.of(coach)));
        ClassEnrollment bobEnrollment = enroll(bob, persistClass("Python", Set.of(coach)));
        Codelab helloWorld = persistCodelab("Hello world");

        persistComment(helloWorld, adaEnrollment, ada, "My own question", NOW.minusHours(4));
        persistComment(helloWorld, adaEnrollment, coach, "Try a loop", NOW.minusHours(3));
        persistComment(helloWorld, pastEnrollment, coach, "Past class reply", NOW.minusHours(2));
        persistComment(helloWorld, adaEnrollment, coach, "Already read", NOW.minusHours(1)).markAsRead();
        persistComment(helloWorld, bobEnrollment, coach, "Reply to Bob", NOW);
        flushAndClear();

        mockMvc.perform(get(NOTIFICATIONS_URL).with(studentToken("kc-ada")))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$", hasSize(2)))
               .andExpect(jsonPath("$[0].enrollmentId").value(pastEnrollment.getId()))
               .andExpect(jsonPath("$[0].latestContent").value("Past class reply"))
               .andExpect(jsonPath("$[1].enrollmentId").value(adaEnrollment.getId()))
               .andExpect(jsonPath("$[1].unreadCount").value(1))
               .andExpect(jsonPath("$[1].latestAuthorName").value("kc-coach"))
               .andExpect(jsonPath("$[1].latestContent").value("Try a loop"));
    }

    @Test
    void markThreadAsRead_asStudent_worksForAThreadOfAPastClass() throws Exception {
        User coach = persistUser("kc-coach");
        User ada = persistUser("kc-ada");
        ClassEnrollment pastEnrollment = enroll(ada, persistClass("Java", Set.of(coach)));
        pastEnrollment.leave(TODAY.minusDays(5));
        Codelab helloWorld = persistCodelab("Hello world");
        CodelabComment reply = persistComment(helloWorld, pastEnrollment, coach, "Reply", NOW.minusHours(1));
        flushAndClear();

        mockMvc.perform(put(MARK_READ_URL, helloWorld.getId(), pastEnrollment.getId())
                                .with(studentToken("kc-ada")))
               .andExpect(status().isNoContent());

        assertThat(isRead(reply)).isTrue();
    }

    @Test
    void getNotifications_withoutToken_returns401() throws Exception {
        mockMvc.perform(get(NOTIFICATIONS_URL))
               .andExpect(status().isUnauthorized());
    }

    // ---------- PUT /codelabs/{codelabId}/comments/enrollments/{enrollmentId}/read ----------

    @Test
    void markThreadAsRead_asCoach_marksStudentCommentsOfThatThreadOnly() throws Exception {
        User coach = persistUser("kc-coach");
        User ada = persistUser("kc-ada");
        ClassEnrollment enrollment = enroll(ada, persistClass("Java", Set.of(coach)));
        Codelab helloWorld = persistCodelab("Hello world");
        Codelab loops = persistCodelab("Loops");

        CodelabComment question = persistComment(helloWorld, enrollment, ada, "Question", NOW.minusHours(2));
        CodelabComment otherCodelab = persistComment(loops, enrollment, ada, "Other codelab", NOW.minusHours(1));
        flushAndClear();

        mockMvc.perform(put(MARK_READ_URL, helloWorld.getId(), enrollment.getId()).with(coachToken("kc-coach")))
               .andExpect(status().isNoContent());

        assertThat(isRead(question)).isTrue();
        assertThat(isRead(otherCodelab)).isFalse();
    }

    @Test
    void markThreadAsRead_asStudent_marksCoachRepliesButNotOwnComments() throws Exception {
        User coach = persistUser("kc-coach");
        User ada = persistUser("kc-ada");
        ClassEnrollment enrollment = enroll(ada, persistClass("Java", Set.of(coach)));
        Codelab helloWorld = persistCodelab("Hello world");

        CodelabComment question = persistComment(helloWorld, enrollment, ada, "Question", NOW.minusHours(2));
        CodelabComment reply = persistComment(helloWorld, enrollment, coach, "Reply", NOW.minusHours(1));
        flushAndClear();

        mockMvc.perform(put(MARK_READ_URL, helloWorld.getId(), enrollment.getId()).with(studentToken("kc-ada")))
               .andExpect(status().isNoContent());

        assertThat(isRead(reply)).isTrue();
        assertThat(isRead(question)).isFalse();
    }

    @Test
    void markThreadAsRead_coachOfAnotherClass_returns403() throws Exception {
        persistUser("kc-other-coach");
        User ada = persistUser("kc-ada");
        ClassEnrollment enrollment = enroll(ada, persistClass("Java", Set.of()));
        Codelab helloWorld = persistCodelab("Hello world");
        flushAndClear();

        mockMvc.perform(put(MARK_READ_URL, helloWorld.getId(), enrollment.getId())
                                .with(coachToken("kc-other-coach")))
               .andExpect(status().isForbidden());
    }

    @Test
    void markThreadAsRead_otherStudentsThread_returns403() throws Exception {
        User ada = persistUser("kc-ada");
        persistUser("kc-bob");
        ClassEnrollment enrollment = enroll(ada, persistClass("Java", Set.of()));
        Codelab helloWorld = persistCodelab("Hello world");
        flushAndClear();

        mockMvc.perform(put(MARK_READ_URL, helloWorld.getId(), enrollment.getId()).with(studentToken("kc-bob")))
               .andExpect(status().isForbidden());
    }

    @Test
    void markThreadAsRead_unknownEnrollment_returns404() throws Exception {
        Codelab helloWorld = persistCodelab("Hello world");
        flushAndClear();

        mockMvc.perform(put(MARK_READ_URL, helloWorld.getId(), 999_999L).with(coachToken("kc-coach")))
               .andExpect(status().isNotFound());
    }

    @Test
    void markThreadAsRead_unknownCodelab_returns404() throws Exception {
        User ada = persistUser("kc-ada");
        ClassEnrollment enrollment = enroll(ada, persistClass("Java", Set.of()));
        flushAndClear();

        mockMvc.perform(put(MARK_READ_URL, 999_999L, enrollment.getId()).with(studentToken("kc-ada")))
               .andExpect(status().isNotFound());
    }

    // ---------- answering in a thread reads the other side's comments ----------

    @Test
    void replyToStudent_marksTheStudentsCommentsInThatThreadAsRead() throws Exception {
        User coach = persistUser("kc-coach");
        User ada = persistUser("kc-ada");
        ClassEnrollment enrollment = enroll(ada, persistClass("Java", Set.of(coach)));
        Codelab helloWorld = persistCodelab("Hello world");
        CodelabComment question = persistComment(helloWorld, enrollment, ada, "Question", NOW.minusHours(1));
        flushAndClear();

        mockMvc.perform(post(COACH_REPLY_URL, helloWorld.getId(), enrollment.getId())
                                .with(coachToken("kc-coach"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"content\": \"Try a loop\"}"))
               .andExpect(status().isCreated())
               .andExpect(jsonPath("$.read").value(false));

        assertThat(isRead(question)).isTrue();
    }

    @Test
    void addMyComment_marksCoachRepliesInOwnThreadAsRead() throws Exception {
        User coach = persistUser("kc-coach");
        User ada = persistUser("kc-ada");
        ClassEnrollment enrollment = enroll(ada, persistClass("Java", Set.of(coach)));
        Codelab helloWorld = persistCodelab("Hello world");
        CodelabComment reply = persistComment(helloWorld, enrollment, coach, "Try a loop", NOW.minusHours(1));
        flushAndClear();

        mockMvc.perform(post(MY_COMMENTS_URL, helloWorld.getId())
                                .with(studentToken("kc-ada"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"content\": \"Thanks!\"}"))
               .andExpect(status().isCreated());

        assertThat(isRead(reply)).isTrue();
    }

    // ---------- helpers ----------

    private boolean isRead(CodelabComment comment) {
        entityManager.flush();
        entityManager.clear();
        return codelabCommentRepository.findById(comment.getId()).orElseThrow().isRead();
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

    private CodelabComment persistComment(Codelab codelab, ClassEnrollment enrollment, User author, String content,
                                          LocalDateTime createdAt) {
        CodelabComment comment = new CodelabComment(codelab, enrollment, author, content, createdAt);
        entityManager.persist(comment);
        return comment;
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}