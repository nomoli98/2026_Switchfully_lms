package com.application.lms.codelabProgress.repository;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.codelab.domain.Codelab;
import com.application.lms.codelab.repository.CodelabRepository;
import com.application.lms.codelabProgress.domain.CodelabProgress;
import com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum;
import com.application.lms.course.domain.Course;
import com.application.lms.courseModule.domain.CourseModule;
import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClassCourse.domain.SchoolClassCourse;
import com.application.lms.schoolClassCourse.repository.SchoolClassCourseRepository;
import com.application.lms.subModule.domain.SubModule;
import com.application.lms.user.domain.User;
import jakarta.persistence.EntityManager;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;

import static com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum.BUSY;
import static com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum.DONE;
import static com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum.NOT_STARTED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * The queries behind the progress percentages.
 * <p>
 * Class "Java":
 * <pre>
 *  1. Backend   -> 1. Basics  -> 1. Variables  (Hello world, FizzBuzz)
 *                               2. Loops      (While)
 *                 2. OOP     -> 1. Classes    (Animal)
 *  2. Frontend  -> 1. Basics  (the same module as in Backend)
 *                 2. Angular -> 1. Components (Counter)
 *                 3. Empty module (no submodules)
 *  3. Empty course (no modules)
 * </pre>
 * Class ".NET": C# -> C# basics -> Syntax (Hello C#).
 * Not in any class: the "Unused" submodule (Old codelab) and a codelab without submodule.
 */
@SpringBootTest
@Transactional
class CodelabProgressAverageQueriesTest {

    private static final LocalDate JOINED = LocalDate.of(2026, 9, 1);
    private static final LocalDate LEFT = LocalDate.of(2026, 10, 15);
    private static final LocalDateTime UPDATED = LocalDateTime.of(2026, 12, 9, 10, 0);

    // the fields of each query result, checked as tuples
    private static final String[] SUB_MODULE_COUNT = {"subModuleId", "count"};
    private static final String[] DONE_COUNT = {"studentId", "subModuleId", "count"};
    private static final String[] STRUCTURE_ROW =
            {"courseId", "courseName", "moduleId", "moduleName", "subModuleId", "subModuleName"};

    @Autowired
    private CodelabRepository codelabRepository;

    @Autowired
    private CodelabProgressRepository codelabProgressRepository;

    @Autowired
    private SchoolClassCourseRepository schoolClassCourseRepository;

    @Autowired
    private EntityManager entityManager;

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
    private SubModule syntax;

    private Codelab helloWorld;
    private Codelab fizzBuzz;
    private Codelab whileLoop;
    private Codelab animal;
    private Codelab counter;
    private Codelab helloCsharp;

    @BeforeEach
    void setUp() {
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

        java = persistClass("Java");
        persist(new SchoolClassCourse(java, backend, 1L));
        persist(new SchoolClassCourse(java, frontend, 2L));
        persist(new SchoolClassCourse(java, emptyCourse, 3L));

        LearningModule csharpBasics = persist(new LearningModule("C# basics"));
        syntax = persist(new SubModule("Syntax", csharpBasics, 1L));
        helloCsharp = persist(new Codelab("Hello C#", syntax, 1L));
        Course csharp = persist(new Course("C#"));
        persist(new CourseModule(csharp, csharpBasics, 1L));
        dotnet = persistClass(".NET");
        persist(new SchoolClassCourse(dotnet, csharp, 1L));

        LearningModule unusedModule = persist(new LearningModule("Unused module"));
        SubModule unused = persist(new SubModule("Unused", unusedModule, 1L));
        persist(new Codelab("Old codelab", unused, 1L));
        persist(new Codelab("Not in a submodule", null, 1L));
    }

    // ---------- CodelabRepository.countPerSubModuleInClass ----------

    @Test
    void countPerSubModuleInClass_countsTheCodelabsOfEverySubModuleOfTheClass() {
        flushAndClear();

        assertThat(codelabRepository.countPerSubModuleInClass(java.getId()))
                .extracting(SUB_MODULE_COUNT)
                .containsExactlyInAnyOrder(
                        tuple(variables.getId(), 2L),
                        tuple(loops.getId(), 1L),
                        tuple(classes.getId(), 1L),
                        tuple(components.getId(), 1L));
    }

    @Test
    void countPerSubModuleInClass_moduleInTwoCoursesOfTheClass_isCountedOnce() {
        flushAndClear();

        // Basics is in Backend and in Frontend, Variables still has only 2 codelabs
        assertThat(codelabRepository.countPerSubModuleInClass(java.getId()))
                .filteredOn("subModuleId", variables.getId())
                .extracting(SUB_MODULE_COUNT)
                .containsExactly(tuple(variables.getId(), 2L));
    }

    @Test
    void countPerSubModuleInClass_ignoresOtherClassesAndUnusedSubModules() {
        flushAndClear();

        assertThat(codelabRepository.countPerSubModuleInClass(dotnet.getId()))
                .extracting(SUB_MODULE_COUNT)
                .containsExactly(tuple(syntax.getId(), 1L));
    }

    @Test
    void countPerSubModuleInClass_classWithoutCourses_returnsEmptyList() {
        SchoolClass empty = persistClass("Empty");
        flushAndClear();

        assertThat(codelabRepository.countPerSubModuleInClass(empty.getId())).isEmpty();
    }

    @Test
    void countPerSubModuleInClass_unknownClass_returnsEmptyList() {
        flushAndClear();

        assertThat(codelabRepository.countPerSubModuleInClass(999_999L)).isEmpty();
    }

    // ---------- CodelabProgressRepository.countPerStudentAndSubModule ----------

    @Test
    void countPerStudentAndSubModule_countsTheProgressWithTheStatusPerStudentAndSubModule() {
        User anna = persistUser("kc-anna");
        User bob = persistUser("kc-bob");
        ClassEnrollment annaInJava = enroll(anna, java, null);
        ClassEnrollment bobInJava = enroll(bob, java, null);
        progress(annaInJava, helloWorld, DONE);
        progress(annaInJava, fizzBuzz, DONE);
        progress(annaInJava, whileLoop, BUSY);
        progress(annaInJava, animal, DONE);
        progress(bobInJava, helloWorld, DONE);
        progress(bobInJava, fizzBuzz, NOT_STARTED);
        flushAndClear();

        assertThat(codelabProgressRepository.countPerStudentAndSubModule(java.getId(), DONE))
                .extracting(DONE_COUNT)
                .containsExactlyInAnyOrder(
                        tuple(anna.getId(), variables.getId(), 2L),
                        tuple(anna.getId(), classes.getId(), 1L),
                        tuple(bob.getId(), variables.getId(), 1L));
    }

    @Test
    void countPerStudentAndSubModule_usesTheGivenStatus() {
        User anna = persistUser("kc-anna");
        ClassEnrollment annaInJava = enroll(anna, java, null);
        progress(annaInJava, helloWorld, DONE);
        progress(annaInJava, whileLoop, BUSY);
        flushAndClear();

        assertThat(codelabProgressRepository.countPerStudentAndSubModule(java.getId(), BUSY))
                .extracting(DONE_COUNT)
                .containsExactly(tuple(anna.getId(), loops.getId(), 1L));
    }

    @Test
    void countPerStudentAndSubModule_ignoresStudentsWhoLeftTheClass() {
        User carl = persistUser("kc-carl");
        progress(enroll(carl, java, LEFT), helloWorld, DONE);
        flushAndClear();

        assertThat(codelabProgressRepository.countPerStudentAndSubModule(java.getId(), DONE)).isEmpty();
    }

    @Test
    void countPerStudentAndSubModule_studentWhoRejoinedTheClass_onlyCountsTheCurrentEnrollment() {
        User eve = persistUser("kc-eve");
        progress(enroll(eve, java, LEFT), helloWorld, DONE);
        progress(enroll(eve, java, null), helloWorld, DONE);
        flushAndClear();

        assertThat(codelabProgressRepository.countPerStudentAndSubModule(java.getId(), DONE))
                .extracting(DONE_COUNT)
                .containsExactly(tuple(eve.getId(), variables.getId(), 1L));
    }

    @Test
    void countPerStudentAndSubModule_ignoresOtherClasses() {
        User dora = persistUser("kc-dora");
        progress(enroll(dora, dotnet, null), helloCsharp, DONE);
        flushAndClear();

        assertThat(codelabProgressRepository.countPerStudentAndSubModule(java.getId(), DONE)).isEmpty();
    }

    @Test
    void countPerStudentAndSubModule_classWithoutProgress_returnsEmptyList() {
        flushAndClear();

        assertThat(codelabProgressRepository.countPerStudentAndSubModule(java.getId(), DONE)).isEmpty();
    }

    // ---------- CodelabProgressRepository.countPerSubModuleForStudent ----------

    @Test
    void countPerSubModuleForStudent_returnsOnlyTheCountsOfThatStudent() {
        User anna = persistUser("kc-anna");
        User bob = persistUser("kc-bob");
        ClassEnrollment annaInJava = enroll(anna, java, null);
        progress(annaInJava, helloWorld, DONE);
        progress(annaInJava, fizzBuzz, DONE);
        progress(annaInJava, counter, DONE);
        progress(annaInJava, animal, BUSY);
        progress(enroll(bob, java, null), whileLoop, DONE);
        flushAndClear();

        assertThat(codelabProgressRepository.countPerSubModuleForStudent(java.getId(), anna.getId(), DONE))
                .extracting(DONE_COUNT)
                .containsExactlyInAnyOrder(
                        tuple(anna.getId(), variables.getId(), 2L),
                        tuple(anna.getId(), components.getId(), 1L));
    }

    @Test
    void countPerSubModuleForStudent_studentWhoLeftTheClass_returnsEmptyList() {
        User carl = persistUser("kc-carl");
        progress(enroll(carl, java, LEFT), helloWorld, DONE);
        flushAndClear();

        assertThat(codelabProgressRepository.countPerSubModuleForStudent(java.getId(), carl.getId(), DONE)).isEmpty();
    }

    @Test
    void countPerSubModuleForStudent_studentWhoRejoinedTheClass_onlyCountsTheCurrentEnrollment() {
        User eve = persistUser("kc-eve");
        progress(enroll(eve, java, LEFT), helloWorld, DONE);
        ClassEnrollment current = enroll(eve, java, null);
        progress(current, helloWorld, DONE);
        progress(current, fizzBuzz, DONE);
        flushAndClear();

        assertThat(codelabProgressRepository.countPerSubModuleForStudent(java.getId(), eve.getId(), DONE))
                .extracting(DONE_COUNT)
                .containsExactly(tuple(eve.getId(), variables.getId(), 2L));
    }

    @Test
    void countPerSubModuleForStudent_progressInAnotherClass_isNotCounted() {
        User dora = persistUser("kc-dora");
        progress(enroll(dora, dotnet, LEFT), helloCsharp, DONE);
        progress(enroll(dora, java, null), helloWorld, DONE);
        flushAndClear();

        assertThat(codelabProgressRepository.countPerSubModuleForStudent(java.getId(), dora.getId(), DONE))
                .extracting(DONE_COUNT)
                .containsExactly(tuple(dora.getId(), variables.getId(), 1L));
    }

    // ---------- SchoolClassCourseRepository.findStructureOfClass ----------

    @Test
    void findStructureOfClass_returnsEveryCourseModuleAndSubModuleInPositionOrder() {
        flushAndClear();

        assertThat(schoolClassCourseRepository.findStructureOfClass(java.getId()))
                .extracting(STRUCTURE_ROW)
                .containsExactly(
                        row(backend, basics, variables),
                        row(backend, basics, loops),
                        row(backend, oop, classes),
                        row(frontend, basics, variables),
                        row(frontend, basics, loops),
                        row(frontend, angular, components),
                        row(frontend, emptyModule, null),
                        row(emptyCourse, null, null));
    }

    @Test
    void findStructureOfClass_followsThePositionsNotTheInsertOrder() {
        LearningModule late = persist(new LearningModule("Late"));
        SubModule second = persist(new SubModule("Second", late, 2L));
        SubModule first = persist(new SubModule("First", late, 1L));
        Course course = persist(new Course("Course"));
        persist(new CourseModule(course, late, 1L));
        SchoolClass schoolClass = persistClass("Ordered");
        persist(new SchoolClassCourse(schoolClass, course, 1L));
        flushAndClear();

        assertThat(schoolClassCourseRepository.findStructureOfClass(schoolClass.getId()))
                .extracting("subModuleName")
                .containsExactly("First", "Second");
    }

    @Test
    void findStructureOfClass_ignoresOtherClasses() {
        flushAndClear();

        assertThat(schoolClassCourseRepository.findStructureOfClass(dotnet.getId()))
                .extracting("courseName")
                .containsOnly("C#");
    }

    @Test
    void findStructureOfClass_classWithoutCourses_returnsEmptyList() {
        SchoolClass empty = persistClass("Empty");
        flushAndClear();

        assertThat(schoolClassCourseRepository.findStructureOfClass(empty.getId())).isEmpty();
    }

    // ---------- helpers ----------

    private Tuple row(Course course, LearningModule module, SubModule subModule) {
        return tuple(course.getId(), course.getName(),
                     module == null ? null : module.getId(),
                     module == null ? null : module.getName(),
                     subModule == null ? null : subModule.getId(),
                     subModule == null ? null : subModule.getName());
    }

    private <T> T persist(T entity) {
        entityManager.persist(entity);
        return entity;
    }

    private User persistUser(String keycloakId) {
        return persist(new User(keycloakId, keycloakId + "@example.com", keycloakId));
    }

    private SchoolClass persistClass(String name) {
        return persist(new SchoolClass(name, LocalDate.of(2026, 9, 1), LocalDate.of(2027, 6, 1), new HashSet<>()));
    }

    private ClassEnrollment enroll(User student, SchoolClass schoolClass, LocalDate leftAt) {
        return persist(new ClassEnrollment(student, schoolClass, JOINED, leftAt));
    }

    private CodelabProgress progress(ClassEnrollment enrollment, Codelab codelab, CodelabProgressStatusEnum status) {
        return persist(new CodelabProgress(enrollment, codelab, status, UPDATED));
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
