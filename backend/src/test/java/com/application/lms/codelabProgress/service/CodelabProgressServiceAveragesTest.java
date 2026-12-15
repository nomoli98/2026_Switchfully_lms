package com.application.lms.codelabProgress.service;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.codelab.domain.Codelab;
import com.application.lms.codelabProgress.domain.CodelabProgress;
import com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum;
import com.application.lms.codelabProgress.dtos.ClassProgressDto;
import com.application.lms.codelabProgress.dtos.StudentProgressOverviewDto;
import com.application.lms.course.domain.Course;
import com.application.lms.courseModule.domain.CourseModule;
import com.application.lms.exception.notFound.ClassNotFoundException;
import com.application.lms.exception.notFound.EnrollmentNotFoundException;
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
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum.BUSY;
import static com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum.DONE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

/**
 * The averages of {@link CodelabProgressService}, on real data in the test database.
 * <p>
 * Class "Java" (coach kc-coach), 5 codelabs:
 * <pre>
 *  1. Backend      -> 1. Basics  -> 1. Variables  (Hello world, FizzBuzz)
 *                                  2. Loops      (While)
 *                    2. OOP     -> 1. Classes    (Animal)
 *  2. Frontend     -> 1. Basics  (the same module as in Backend)
 *                    2. Angular -> 1. Components (Counter)
 *                    3. Empty module (no submodules)
 *  3. Empty course (no modules)
 * </pre>
 * Class ".NET" (coach kc-coach), 1 codelab: C# -> C# basics -> Syntax (Hello C#).
 * Not in any class: the "Unused" submodule with "Old codelab".
 */
@SpringBootTest
@Transactional
@WithMockUser(authorities = "coach")
class CodelabProgressServiceAveragesTest {

    private static final LocalDate JOINED = LocalDate.of(2026, 9, 1);
    private static final LocalDate LEFT = LocalDate.of(2026, 10, 15);
    private static final LocalDateTime UPDATED = LocalDateTime.of(2026, 12, 9, 10, 0);

    // the fields checked in the lists of the responses
    private static final String[] STUDENT = {"studentId", "displayName", "percentage"};
    private static final String[] COURSE = {"id", "name", "done", "total", "percentage"};
    private static final String[] MODULE = {"id", "name", "courseId", "done", "total", "percentage"};
    private static final String[] SUB_MODULE = {"id", "name", "moduleId", "done", "total", "percentage"};

    @Autowired
    private CodelabProgressService codelabProgressService;

    @Autowired
    private EntityManager entityManager;

    private User coach;
    private SchoolClass java;
    private SchoolClass dotnet;

    private Course backend;
    private Course frontend;
    private Course emptyCourse;

    private LearningModule basics;
    private LearningModule oop;
    private LearningModule angular;
    private LearningModule emptyModule;

    private SubModule variables;
    private SubModule loops;
    private SubModule classes;
    private SubModule components;

    private Codelab helloWorld;
    private Codelab fizzBuzz;
    private Codelab whileLoop;
    private Codelab animal;
    private Codelab counter;
    private Codelab helloCsharp;
    private Codelab oldCodelab;

    @BeforeEach
    void setUp() {
        coach = persistUser("kc-coach", "Coach");

        basics = persist(new LearningModule("Basics"));
        oop = persist(new LearningModule("OOP"));
        angular = persist(new LearningModule("Angular"));
        emptyModule = persist(new LearningModule("Empty module"));

        variables = persist(new SubModule("Variables", basics, 1L));
        loops = persist(new SubModule("Loops", basics, 2L));
        classes = persist(new SubModule("Classes", oop, 1L));
        components = persist(new SubModule("Components", angular, 1L));

        helloWorld = persist(new Codelab("Hello world", variables, 1L));
        fizzBuzz = persist(new Codelab("FizzBuzz", variables, 2L));
        whileLoop = persist(new Codelab("While", loops, 1L));
        animal = persist(new Codelab("Animal", classes, 1L));
        counter = persist(new Codelab("Counter", components, 1L));

        backend = persist(new Course("Backend"));
        frontend = persist(new Course("Frontend"));
        emptyCourse = persist(new Course("Empty course"));
        persist(new CourseModule(backend, basics, 1L));
        persist(new CourseModule(backend, oop, 2L));
        persist(new CourseModule(frontend, basics, 1L));
        persist(new CourseModule(frontend, angular, 2L));
        persist(new CourseModule(frontend, emptyModule, 3L));

        java = persistClass("Java", coach);
        persist(new SchoolClassCourse(java, backend, 1L));
        persist(new SchoolClassCourse(java, frontend, 2L));
        persist(new SchoolClassCourse(java, emptyCourse, 3L));

        LearningModule csharpBasics = persist(new LearningModule("C# basics"));
        SubModule syntax = persist(new SubModule("Syntax", csharpBasics, 1L));
        helloCsharp = persist(new Codelab("Hello C#", syntax, 1L));
        Course csharp = persist(new Course("C#"));
        persist(new CourseModule(csharp, csharpBasics, 1L));
        dotnet = persistClass(".NET", coach);
        persist(new SchoolClassCourse(dotnet, csharp, 1L));

        LearningModule unusedModule = persist(new LearningModule("Unused module"));
        SubModule unused = persist(new SubModule("Unused", unusedModule, 1L));
        oldCodelab = persist(new Codelab("Old codelab", unused, 1L));
    }

    // ---------- getClassProgress ----------

    @Test
    void getClassProgress_givesEveryStudentTheShareOfDoneCodelabsOfTheClass() {
        User anna = persistUser("kc-anna", "Anna");
        User bob = persistUser("kc-bob", "Bob");
        User carl = persistUser("kc-carl", "Carl");
        done(enroll(anna, java, null), helloWorld, fizzBuzz, counter);
        done(enroll(bob, java, null), whileLoop);
        enroll(carl, java, null);
        flushAndClear();

        ClassProgressDto result = codelabProgressService.getClassProgress(java.getId());

        // Anna 3/5 = 60, Bob 1/5 = 20, Carl 0/5 = 0, average (60 + 20 + 0) / 3 = 26.67
        assertThat(result.classId()).isEqualTo(java.getId());
        assertThat(result.className()).isEqualTo("Java");
        assertThat(result.averagePercentage()).isEqualTo(27);
        assertThat(result.students()).extracting(STUDENT).containsExactly(
                tuple(anna.getId(), "Anna", 60),
                tuple(bob.getId(), "Bob", 20),
                tuple(carl.getId(), "Carl", 0));
    }

    @Test
    void getClassProgress_onlyCountsDoneCodelabs() {
        User anna = persistUser("kc-anna", "Anna");
        ClassEnrollment annaInJava = enroll(anna, java, null);
        done(annaInJava, helloWorld);
        progress(annaInJava, fizzBuzz, BUSY);
        progress(annaInJava, animal, CodelabProgressStatusEnum.FEEDBACK_NEEDED);
        flushAndClear();

        assertThat(codelabProgressService.getClassProgress(java.getId()).students())
                .extracting(STUDENT)
                .containsExactly(tuple(anna.getId(), "Anna", 20));
    }

    @Test
    void getClassProgress_sortsTheStudentsByName() {
        enroll(persistUser("kc-carl", "Carl"), java, null);
        enroll(persistUser("kc-anna", "Anna"), java, null);
        enroll(persistUser("kc-bob", "Bob"), java, null);
        flushAndClear();

        assertThat(codelabProgressService.getClassProgress(java.getId()).students())
                .extracting("displayName")
                .containsExactly("Anna", "Bob", "Carl");
    }

    @Test
    void getClassProgress_everythingDone_is100() {
        User anna = persistUser("kc-anna", "Anna");
        done(enroll(anna, java, null), helloWorld, fizzBuzz, whileLoop, animal, counter);
        flushAndClear();

        ClassProgressDto result = codelabProgressService.getClassProgress(java.getId());

        assertThat(result.students()).extracting(STUDENT).containsExactly(tuple(anna.getId(), "Anna", 100));
        assertThat(result.averagePercentage()).isEqualTo(100);
    }

    @Test
    void getClassProgress_roundsToTheNearestWholePercentage() {
        LearningModule module = persist(new LearningModule("Three"));
        SubModule subModule = persist(new SubModule("Three codelabs", module, 1L));
        Codelab first = persist(new Codelab("First", subModule, 1L));
        Codelab second = persist(new Codelab("Second", subModule, 2L));
        persist(new Codelab("Third", subModule, 3L));
        Course course = persist(new Course("Small course"));
        persist(new CourseModule(course, module, 1L));
        SchoolClass small = persistClass("Small", coach);
        persist(new SchoolClassCourse(small, course, 1L));
        User anna = persistUser("kc-anna", "Anna");
        User bob = persistUser("kc-bob", "Bob");
        done(enroll(anna, small, null), first);
        done(enroll(bob, small, null), first, second);
        flushAndClear();

        ClassProgressDto result = codelabProgressService.getClassProgress(small.getId());

        // 1/3 = 33.3, 2/3 = 66.7, average (33 + 67) / 2 = 50
        assertThat(result.students()).extracting(STUDENT).containsExactly(
                tuple(anna.getId(), "Anna", 33),
                tuple(bob.getId(), "Bob", 67));
        assertThat(result.averagePercentage()).isEqualTo(50);
    }

    @Test
    void getClassProgress_ignoresDoneCodelabsThatAreNotInTheClass() {
        User anna = persistUser("kc-anna", "Anna");
        done(enroll(anna, java, null), helloWorld, oldCodelab);
        flushAndClear();

        assertThat(codelabProgressService.getClassProgress(java.getId()).students())
                .extracting(STUDENT)
                .containsExactly(tuple(anna.getId(), "Anna", 20));
    }

    @Test
    void getClassProgress_doesNotListStudentsWhoLeftTheClass() {
        User anna = persistUser("kc-anna", "Anna");
        User carl = persistUser("kc-carl", "Carl");
        enroll(anna, java, null);
        done(enroll(carl, java, LEFT), helloWorld, fizzBuzz);
        flushAndClear();

        ClassProgressDto result = codelabProgressService.getClassProgress(java.getId());

        assertThat(result.students()).extracting(STUDENT).containsExactly(tuple(anna.getId(), "Anna", 0));
        assertThat(result.averagePercentage()).isZero();
    }

    @Test
    void getClassProgress_studentWhoRejoinedTheClass_onlyCountsTheCurrentEnrollment() {
        User eve = persistUser("kc-eve", "Eve");
        done(enroll(eve, java, LEFT), helloWorld, fizzBuzz, whileLoop);
        done(enroll(eve, java, null), helloWorld);
        flushAndClear();

        assertThat(codelabProgressService.getClassProgress(java.getId()).students())
                .extracting(STUDENT)
                .containsExactly(tuple(eve.getId(), "Eve", 20));
    }

    @Test
    void getClassProgress_classWithoutCodelabs_givesEveryone0() {
        SchoolClass empty = persistClass("Empty", coach);
        enroll(persistUser("kc-anna", "Anna"), empty, null);
        enroll(persistUser("kc-bob", "Bob"), empty, null);
        flushAndClear();

        ClassProgressDto result = codelabProgressService.getClassProgress(empty.getId());

        assertThat(result.students()).extracting("percentage").containsExactly(0, 0);
        assertThat(result.averagePercentage()).isZero();
    }

    @Test
    void getClassProgress_classWithoutStudents_hasNoStudentsAndAverage0() {
        flushAndClear();

        ClassProgressDto result = codelabProgressService.getClassProgress(java.getId());

        assertThat(result.students()).isEmpty();
        assertThat(result.averagePercentage()).isZero();
    }

    @Test
    void getClassProgress_unknownClass_throwsNotFound() {
        flushAndClear();

        assertThatThrownBy(() -> codelabProgressService.getClassProgress(999_999L))
                .isInstanceOf(ClassNotFoundException.class)
                .hasMessage("No class was found for id: 999999");
    }

    // ---------- getProgressOfCoachClasses ----------

    @Test
    void getProgressOfCoachClasses_returnsTheProgressOfEveryClassOfTheCoach() {
        User anna = persistUser("kc-anna", "Anna");
        User bob = persistUser("kc-bob", "Bob");
        done(enroll(anna, java, null), helloWorld, fizzBuzz);
        done(enroll(bob, dotnet, null), helloCsharp);
        SchoolClass otherCoachesClass = persistClass("Other", persistUser("kc-other", "Other coach"));
        enroll(persistUser("kc-zoe", "Zoe"), otherCoachesClass, null);
        flushAndClear();

        List<ClassProgressDto> result = codelabProgressService.getProgressOfCoachClasses("kc-coach");

        assertThat(result).extracting("className", "averagePercentage").containsExactlyInAnyOrder(
                tuple("Java", 40),
                tuple(".NET", 100));
        assertThat(result).filteredOn("className", "Java").singleElement()
                          .satisfies(javaProgress -> assertThat(javaProgress.students())
                                  .extracting(STUDENT)
                                  .containsExactly(tuple(anna.getId(), "Anna", 40)));
    }

    @Test
    void getProgressOfCoachClasses_coachWithoutClasses_returnsEmptyList() {
        persistUser("kc-new-coach", "New coach");
        flushAndClear();

        assertThat(codelabProgressService.getProgressOfCoachClasses("kc-new-coach")).isEmpty();
    }

    // ---------- getStudentProgress ----------

    @Test
    void getStudentProgress_givesThePercentageOfEveryCourseModuleAndSubModule() {
        User anna = persistUser("kc-anna", "Anna");
        done(enroll(anna, java, null), helloWorld, fizzBuzz, counter);
        flushAndClear();

        StudentProgressOverviewDto result = codelabProgressService.getStudentProgress(java.getId(), anna.getId());

        assertThat(result.studentId()).isEqualTo(anna.getId());
        assertThat(result.classId()).isEqualTo(java.getId());
        assertThat(result.done()).isEqualTo(3);
        assertThat(result.total()).isEqualTo(5);
        assertThat(result.percentage()).isEqualTo(60);
        assertThat(result.courses()).extracting(COURSE).containsExactly(
                tuple(backend.getId(), "Backend", 2L, 4L, 50),
                tuple(frontend.getId(), "Frontend", 3L, 4L, 75),
                tuple(emptyCourse.getId(), "Empty course", 0L, 0L, 0));
        assertThat(result.modules()).extracting(MODULE).containsExactly(
                tuple(basics.getId(), "Basics", backend.getId(), 2L, 3L, 67),
                tuple(oop.getId(), "OOP", backend.getId(), 0L, 1L, 0),
                tuple(basics.getId(), "Basics", frontend.getId(), 2L, 3L, 67),
                tuple(angular.getId(), "Angular", frontend.getId(), 1L, 1L, 100),
                tuple(emptyModule.getId(), "Empty module", frontend.getId(), 0L, 0L, 0));
        assertThat(result.subModules()).extracting(SUB_MODULE).containsExactly(
                tuple(variables.getId(), "Variables", basics.getId(), 2L, 2L, 100),
                tuple(loops.getId(), "Loops", basics.getId(), 0L, 1L, 0),
                tuple(classes.getId(), "Classes", oop.getId(), 0L, 1L, 0),
                tuple(components.getId(), "Components", angular.getId(), 1L, 1L, 100));
    }

    @Test
    void getStudentProgress_moduleInTwoCourses_isListedOnceForEachCourse_butItsSubModulesOnlyOnce() {
        User anna = persistUser("kc-anna", "Anna");
        enroll(anna, java, null);
        flushAndClear();

        StudentProgressOverviewDto result = codelabProgressService.getStudentProgress(java.getId(), anna.getId());

        assertThat(result.modules()).filteredOn("id", basics.getId())
                                    .extracting("courseId")
                                    .containsExactly(backend.getId(), frontend.getId());
        assertThat(result.subModules()).extracting("id")
                                       .containsExactly(variables.getId(), loops.getId(),
                                                        classes.getId(), components.getId());
    }

    @Test
    void getStudentProgress_moduleInTwoCourses_countsOnlyOnceForTheClass() {
        User anna = persistUser("kc-anna", "Anna");
        done(enroll(anna, java, null), helloWorld, fizzBuzz, whileLoop);
        flushAndClear();

        StudentProgressOverviewDto result = codelabProgressService.getStudentProgress(java.getId(), anna.getId());

        // Basics is in both courses, but the class still has 5 codelabs of which 3 are done
        assertThat(result.done()).isEqualTo(3);
        assertThat(result.total()).isEqualTo(5);
        assertThat(result.percentage()).isEqualTo(60);
    }

    @Test
    void getStudentProgress_nothingDone_isEverywhere0() {
        User anna = persistUser("kc-anna", "Anna");
        progress(enroll(anna, java, null), helloWorld, BUSY);
        flushAndClear();

        StudentProgressOverviewDto result = codelabProgressService.getStudentProgress(java.getId(), anna.getId());

        assertThat(result.percentage()).isZero();
        assertThat(result.courses()).extracting("percentage").containsOnly(0);
        assertThat(result.modules()).extracting("percentage").containsOnly(0);
        assertThat(result.subModules()).extracting("percentage").containsOnly(0);
    }

    @Test
    void getStudentProgress_ignoresDoneCodelabsThatAreNotInTheClass() {
        User anna = persistUser("kc-anna", "Anna");
        done(enroll(anna, java, null), counter, oldCodelab);
        flushAndClear();

        StudentProgressOverviewDto result = codelabProgressService.getStudentProgress(java.getId(), anna.getId());

        assertThat(result.done()).isEqualTo(1);
        assertThat(result.percentage()).isEqualTo(20);
        assertThat(result.subModules()).extracting("name").doesNotContain("Unused");
    }

    @Test
    void getStudentProgress_progressInAnotherClass_isNotCounted() {
        User anna = persistUser("kc-anna", "Anna");
        done(enroll(anna, dotnet, LEFT), helloCsharp);
        done(enroll(anna, java, null), helloWorld);
        flushAndClear();

        StudentProgressOverviewDto result = codelabProgressService.getStudentProgress(java.getId(), anna.getId());

        assertThat(result.done()).isEqualTo(1);
        assertThat(result.percentage()).isEqualTo(20);
    }

    @Test
    void getStudentProgress_classWithoutCourses_returnsAnEmptyOverview() {
        SchoolClass empty = persistClass("Empty", coach);
        User anna = persistUser("kc-anna", "Anna");
        enroll(anna, empty, null);
        flushAndClear();

        StudentProgressOverviewDto result = codelabProgressService.getStudentProgress(empty.getId(), anna.getId());

        assertThat(result.done()).isZero();
        assertThat(result.total()).isZero();
        assertThat(result.percentage()).isZero();
        assertThat(result.courses()).isEmpty();
        assertThat(result.modules()).isEmpty();
        assertThat(result.subModules()).isEmpty();
    }

    // ---------- getMyProgress ----------

    @Test
    @WithMockUser(authorities = "student")
    void getMyProgress_usesTheCurrentClassOfTheStudent() {
        User anna = persistUser("kc-anna", "Anna");
        done(enroll(anna, dotnet, LEFT), helloCsharp);
        done(enroll(anna, java, null), helloWorld);
        flushAndClear();

        StudentProgressOverviewDto result = codelabProgressService.getMyProgress("kc-anna");

        assertThat(result.studentId()).isEqualTo(anna.getId());
        assertThat(result.classId()).isEqualTo(java.getId());
        assertThat(result.percentage()).isEqualTo(20);
    }

    @Test
    @WithMockUser(authorities = "student")
    void getMyProgress_studentWithoutCurrentClass_throwsNotFound() {
        User anna = persistUser("kc-anna", "Anna");
        done(enroll(anna, java, LEFT), helloWorld);
        flushAndClear();

        assertThatThrownBy(() -> codelabProgressService.getMyProgress("kc-anna"))
                .isInstanceOf(EnrollmentNotFoundException.class)
                .hasMessage("No current class enrollment was found for student: kc-anna");
    }

    // ---------- helpers ----------

    private <T> T persist(T entity) {
        entityManager.persist(entity);
        return entity;
    }

    private User persistUser(String keycloakId, String displayName) {
        return persist(new User(keycloakId, keycloakId + "@example.com", displayName));
    }

    private SchoolClass persistClass(String name, User... coaches) {
        return persist(new SchoolClass(name, LocalDate.of(2026, 9, 1), LocalDate.of(2027, 6, 1),
                                       new HashSet<>(Set.of(coaches))));
    }

    private ClassEnrollment enroll(User student, SchoolClass schoolClass, LocalDate leftAt) {
        return persist(new ClassEnrollment(student, schoolClass, JOINED, leftAt));
    }

    private void progress(ClassEnrollment enrollment, Codelab codelab, CodelabProgressStatusEnum status) {
        persist(new CodelabProgress(enrollment, codelab, status, UPDATED));
    }

    private void done(ClassEnrollment enrollment, Codelab... codelabs) {
        for (Codelab codelab : codelabs) {
            progress(enrollment, codelab, DONE);
        }
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
