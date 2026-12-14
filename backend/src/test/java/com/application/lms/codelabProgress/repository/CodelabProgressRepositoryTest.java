package com.application.lms.codelabProgress.repository;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.codelab.domain.Codelab;
import com.application.lms.codelabProgress.domain.CodelabProgress;
import com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum;
import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.subModule.domain.SubModule;
import com.application.lms.user.domain.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class CodelabProgressRepositoryTest {

    private static final LocalDate JOINED = LocalDate.of(2026, 9, 1);
    private static final LocalDate LEFT = LocalDate.of(2026, 10, 15);
    private static final LocalDateTime UPDATED = LocalDateTime.of(2026, 12, 9, 10, 0);

    @Autowired
    private CodelabProgressRepository codelabProgressRepository;

    @Autowired
    private EntityManager entityManager;

    private Codelab helloWorld;
    private Codelab fizzBuzz;

    @BeforeEach
    void setUp() {
        LearningModule module = new LearningModule("Basics");
        entityManager.persist(module);
        SubModule variables = new SubModule("Variables", module, 1L);
        entityManager.persist(variables);
        helloWorld = persist(new Codelab("Hello world", variables, 1L));
        fizzBuzz = persist(new Codelab("FizzBuzz", variables, 2L));
    }

    // ---------- status column ----------

    @Test
    void status_isStoredByItsNameSoTheDatabaseCheckAccepts() {
        ClassEnrollment enrollment = enroll(persistUser("kc-s1"), persistClass("Java"), null);
        CodelabProgress progress = persist(new CodelabProgress(enrollment, helloWorld, CodelabProgressStatusEnum.FEEDBACK_NEEDED, UPDATED));
        flushAndClear();

        Object stored = entityManager
                .createNativeQuery("select status from lms.codelab_progress where id = :id")
                .setParameter("id", progress.getId())
                .getSingleResult();

        assertThat(stored).isEqualTo("FEEDBACK_NEEDED");
    }

    @Test
    void status_isReadBackAsTheSameEnum() {
        ClassEnrollment enrollment = enroll(persistUser("kc-s1"), persistClass("Java"), null);
        CodelabProgress progress = persist(new CodelabProgress(enrollment, helloWorld, CodelabProgressStatusEnum.REFACTORING, UPDATED));
        flushAndClear();

        CodelabProgress found = codelabProgressRepository.findById(progress.getId()).orElseThrow();

        assertThat(found.getStatus()).isEqualTo(CodelabProgressStatusEnum.REFACTORING);
        assertThat(found.getUpdatedAt()).isEqualTo(UPDATED);
    }

    // ---------- getAllByClassEnrollment_SchoolClass_IdAndClassEnrollment_LeftAtIsNull ----------

    @Test
    void bySchoolClass_returnsOnlyProgressOfStudentsStillInTheClass() {
        SchoolClass java = persistClass("Java");
        ClassEnrollment current = enroll(persistUser("kc-s1"), java, null);
        ClassEnrollment gone = enroll(persistUser("kc-s2"), java, LEFT);
        progress(current, helloWorld);
        progress(gone, helloWorld);
        flushAndClear();

        List<CodelabProgress> result = codelabProgressRepository
                .getAllByClassEnrollment_SchoolClass_IdAndClassEnrollment_LeftAtIsNull(java.getId());

        assertThat(result).extracting(p -> p.getClassEnrollment().getStudent().getKeycloakId())
                          .containsExactly("kc-s1");
    }

    @Test
    void bySchoolClass_ignoresOtherClasses() {
        SchoolClass java = persistClass("Java");
        SchoolClass dotnet = persistClass(".NET");
        progress(enroll(persistUser("kc-s1"), java, null), helloWorld);
        progress(enroll(persistUser("kc-s2"), dotnet, null), helloWorld);
        flushAndClear();

        List<CodelabProgress> result = codelabProgressRepository
                .getAllByClassEnrollment_SchoolClass_IdAndClassEnrollment_LeftAtIsNull(java.getId());

        assertThat(result).extracting(p -> p.getClassEnrollment().getSchoolClass().getName())
                          .containsExactly("Java");
    }

    // ---------- getAllByClassEnrollment_Student_Id ----------

    @Test
    void byStudentId_returnsEveryProgressOfTheStudent_alsoOfClassesTheyLeft() {
        User anna = persistUser("kc-anna");
        ClassEnrollment old = enroll(anna, persistClass("Old"), LEFT);
        ClassEnrollment current = enroll(anna, persistClass("New"), null);
        progress(old, helloWorld);
        progress(current, helloWorld);
        progress(current, fizzBuzz);
        progress(enroll(persistUser("kc-other"), persistClass("Other"), null), helloWorld);
        flushAndClear();

        List<CodelabProgress> result = codelabProgressRepository.getAllByClassEnrollment_Student_Id(anna.getId());

        assertThat(result).hasSize(3)
                          .allSatisfy(p -> assertThat(p.getClassEnrollment().getStudent().getId()).isEqualTo(anna.getId()));
    }

    @Test
    void byStudentId_unknownStudent_returnsEmptyList() {
        assertThat(codelabProgressRepository.getAllByClassEnrollment_Student_Id(999_999L)).isEmpty();
    }

    // ---------- getAllByClassEnrollment_Student_KeycloakId ----------

    @Test
    void byKeycloakId_returnsOnlyTheProgressOfThatStudent() {
        progress(enroll(persistUser("kc-anna"), persistClass("Java"), null), helloWorld);
        progress(enroll(persistUser("kc-bob"), persistClass(".NET"), null), helloWorld);
        flushAndClear();

        List<CodelabProgress> result = codelabProgressRepository.getAllByClassEnrollment_Student_KeycloakId("kc-anna");

        assertThat(result).extracting(p -> p.getClassEnrollment().getStudent().getKeycloakId())
                          .containsExactly("kc-anna");
    }

    @Test
    void byKeycloakId_unknownStudent_returnsEmptyList() {
        assertThat(codelabProgressRepository.getAllByClassEnrollment_Student_KeycloakId("kc-nobody")).isEmpty();
    }

    // ---------- getAllByClassEnrollment_SchoolClass_Coaches_IdAndClassEnrollment_LeftAtIsNull ----------

    @Test
    void byCoach_returnsProgressOfCurrentStudentsInTheCoachesClasses() {
        User coach = persistUser("kc-coach");
        User otherCoach = persistUser("kc-other-coach");
        SchoolClass java = persistClass("Java", coach);
        SchoolClass dotnet = persistClass(".NET", otherCoach);
        progress(enroll(persistUser("kc-s1"), java, null), helloWorld);
        progress(enroll(persistUser("kc-s2"), java, LEFT), helloWorld);
        progress(enroll(persistUser("kc-s3"), dotnet, null), helloWorld);
        flushAndClear();

        List<CodelabProgress> result = codelabProgressRepository
                .getAllByClassEnrollment_SchoolClass_Coaches_IdAndClassEnrollment_LeftAtIsNull(coach.getId());

        assertThat(result).extracting(p -> p.getClassEnrollment().getStudent().getKeycloakId())
                          .containsExactly("kc-s1");
    }

    @Test
    void byCoach_classWithTwoCoaches_returnsEachProgressOnce() {
        User coach = persistUser("kc-coach");
        User coCoach = persistUser("kc-co-coach");
        SchoolClass java = persistClass("Java", coach, coCoach);
        progress(enroll(persistUser("kc-s1"), java, null), helloWorld);
        flushAndClear();

        List<CodelabProgress> result = codelabProgressRepository
                .getAllByClassEnrollment_SchoolClass_Coaches_IdAndClassEnrollment_LeftAtIsNull(coach.getId());

        assertThat(result).hasSize(1);
    }

    @Test
    void byCoach_coachWithoutClasses_returnsEmptyList() {
        User coach = persistUser("kc-coach");
        progress(enroll(persistUser("kc-s1"), persistClass("Java"), null), helloWorld);
        flushAndClear();

        assertThat(codelabProgressRepository
                .getAllByClassEnrollment_SchoolClass_Coaches_IdAndClassEnrollment_LeftAtIsNull(coach.getId())).isEmpty();
    }

    // ---------- findDistinctByClassEnrollment_SchoolClass_Coaches_KeycloakIdAndClassEnrollment_LeftAtIsNull ----------

    @Test
    void byCoachKeycloakId_returnsProgressOfCurrentStudentsInTheCoachesClasses() {
        User coach = persistUser("kc-coach");
        User otherCoach = persistUser("kc-other-coach");
        SchoolClass java = persistClass("Java", coach);
        SchoolClass dotnet = persistClass(".NET", otherCoach);
        ClassEnrollment s1 = enroll(persistUser("kc-s1"), java, null);
        progress(s1, helloWorld);
        progress(s1, fizzBuzz);
        progress(enroll(persistUser("kc-s2"), java, LEFT), helloWorld);
        progress(enroll(persistUser("kc-s3"), dotnet, null), helloWorld);
        flushAndClear();

        List<CodelabProgress> result = codelabProgressRepository
                .findDistinctByClassEnrollment_SchoolClass_Coaches_KeycloakIdAndClassEnrollment_LeftAtIsNull("kc-coach");

        assertThat(result).extracting(p -> p.getClassEnrollment().getStudent().getKeycloakId())
                          .containsExactly("kc-s1", "kc-s1");
        assertThat(result).extracting(p -> p.getCodelab().getName())
                          .containsExactlyInAnyOrder("Hello world", "FizzBuzz");
    }

    @Test
    void byCoachKeycloakId_coachOfSeveralClasses_returnsProgressOfAllOfThem() {
        User coach = persistUser("kc-coach");
        progress(enroll(persistUser("kc-s1"), persistClass("Java", coach), null), helloWorld);
        progress(enroll(persistUser("kc-s2"), persistClass(".NET", coach), null), helloWorld);
        flushAndClear();

        List<CodelabProgress> result = codelabProgressRepository
                .findDistinctByClassEnrollment_SchoolClass_Coaches_KeycloakIdAndClassEnrollment_LeftAtIsNull("kc-coach");

        assertThat(result).extracting(p -> p.getClassEnrollment().getSchoolClass().getName())
                          .containsExactlyInAnyOrder("Java", ".NET");
    }

    @Test
    void byCoachKeycloakId_classWithTwoCoaches_returnsEachProgressOnce() {
        User coach = persistUser("kc-coach");
        User coCoach = persistUser("kc-co-coach");
        progress(enroll(persistUser("kc-s1"), persistClass("Java", coach, coCoach), null), helloWorld);
        flushAndClear();

        assertThat(codelabProgressRepository
                .findDistinctByClassEnrollment_SchoolClass_Coaches_KeycloakIdAndClassEnrollment_LeftAtIsNull("kc-coach"))
                .hasSize(1);
        assertThat(codelabProgressRepository
                .findDistinctByClassEnrollment_SchoolClass_Coaches_KeycloakIdAndClassEnrollment_LeftAtIsNull("kc-co-coach"))
                .hasSize(1);
    }

    @Test
    void byCoachKeycloakId_coachWithoutClasses_returnsEmptyList() {
        persistUser("kc-coach");
        progress(enroll(persistUser("kc-s1"), persistClass("Java"), null), helloWorld);
        flushAndClear();

        assertThat(codelabProgressRepository
                .findDistinctByClassEnrollment_SchoolClass_Coaches_KeycloakIdAndClassEnrollment_LeftAtIsNull("kc-coach")).isEmpty();
    }

    @Test
    void byCoachKeycloakId_unknownKeycloakId_returnsEmptyList() {
        User coach = persistUser("kc-coach");
        progress(enroll(persistUser("kc-s1"), persistClass("Java", coach), null), helloWorld);
        flushAndClear();

        assertThat(codelabProgressRepository
                .findDistinctByClassEnrollment_SchoolClass_Coaches_KeycloakIdAndClassEnrollment_LeftAtIsNull("kc-nobody")).isEmpty();
    }

    // ---------- getAllByCodelab_IdAndClassEnrollment_LeftAtIsNullOrderByClassEnrollment_SchoolClass_NameAsc ----------

    @Test
    void byCodelab_returnsCurrentStudentsOrderedByClassName() {
        progress(enroll(persistUser("kc-s1"), persistClass("Python"), null), helloWorld);
        progress(enroll(persistUser("kc-s2"), persistClass("Java"), null), helloWorld);
        progress(enroll(persistUser("kc-s3"), persistClass("Kotlin"), null), helloWorld);
        flushAndClear();

        List<CodelabProgress> result = codelabProgressRepository
                .getAllByCodelab_IdAndClassEnrollment_LeftAtIsNullOrderByClassEnrollment_SchoolClass_NameAsc(helloWorld.getId());

        assertThat(result).extracting(p -> p.getClassEnrollment().getSchoolClass().getName())
                          .containsExactly("Java", "Kotlin", "Python");
    }

    @Test
    void byCodelab_ignoresOtherCodelabsAndStudentsWhoLeft() {
        SchoolClass java = persistClass("Java");
        progress(enroll(persistUser("kc-s1"), java, null), helloWorld);
        ClassEnrollment s2 = enroll(persistUser("kc-s2"), java, null);
        progress(s2, fizzBuzz);
        progress(enroll(persistUser("kc-s3"), java, LEFT), helloWorld);
        flushAndClear();

        List<CodelabProgress> result = codelabProgressRepository
                .getAllByCodelab_IdAndClassEnrollment_LeftAtIsNullOrderByClassEnrollment_SchoolClass_NameAsc(helloWorld.getId());

        assertThat(result).extracting(p -> p.getClassEnrollment().getStudent().getKeycloakId())
                          .containsExactly("kc-s1");
    }

    // ---------- helpers ----------

    private <T> T persist(T entity) {
        entityManager.persist(entity);
        return entity;
    }

    private User persistUser(String keycloakId) {
        return persist(new User(keycloakId, keycloakId + "@example.com", keycloakId));
    }

    private SchoolClass persistClass(String name, User... coaches) {
        return persist(new SchoolClass(name, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 6, 1), new HashSet<>(Set.of(coaches))));
    }

    private ClassEnrollment enroll(User student, SchoolClass schoolClass, LocalDate leftAt) {
        return persist(new ClassEnrollment(student, schoolClass, JOINED, leftAt));
    }

    private CodelabProgress progress(ClassEnrollment enrollment, Codelab codelab) {
        return persist(new CodelabProgress(enrollment, codelab, CodelabProgressStatusEnum.NOT_STARTED, UPDATED));
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
