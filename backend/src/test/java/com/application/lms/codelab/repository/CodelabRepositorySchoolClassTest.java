package com.application.lms.codelab.repository;

import com.application.lms.codelab.domain.Codelab;
import com.application.lms.course.domain.Course;
import com.application.lms.courseModule.domain.CourseModule;
import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClassCourse.domain.SchoolClassCourse;
import com.application.lms.subModule.domain.SubModule;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests {@link CodelabRepository#findAllBySchoolClassId(Long)}, which decides
 * which codelabs get a progress row when a student enrolls.
 */
@SpringBootTest
@Transactional
class CodelabRepositorySchoolClassTest {

    @Autowired
    private CodelabRepository codelabRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void findAllBySchoolClassId_returnsTheCodelabsOfAllCoursesOfTheClass() {
        SchoolClass java = persistClass("Java");
        Course basics = persist(new Course("Basics"));
        Course spring = persist(new Course("Spring"));
        persist(new SchoolClassCourse(java, basics, 1L));
        persist(new SchoolClassCourse(java, spring, 2L));
        SubModule variables = subModuleIn(basics, "Variables");
        SubModule beans = subModuleIn(spring, "Beans");
        persist(new Codelab("Hello world", variables, 1L));
        persist(new Codelab("Inject a bean", beans, 1L));
        flushAndClear();

        List<Codelab> result = codelabRepository.findAllBySchoolClassId(java.getId());

        assertThat(result).extracting(Codelab::getName).containsExactly("Hello world", "Inject a bean");
    }

    @Test
    void findAllBySchoolClassId_ordersByCourseThenModuleThenSubModuleThenCodelabPosition() {
        SchoolClass java = persistClass("Java");
        Course first = persist(new Course("First"));
        Course second = persist(new Course("Second"));
        // stored in the "wrong" order on purpose: only the positions may decide the order
        persist(new SchoolClassCourse(java, second, 2L));
        persist(new SchoolClassCourse(java, first, 1L));

        LearningModule moduleB = persist(new LearningModule("Module B"));
        LearningModule moduleA = persist(new LearningModule("Module A"));
        persist(new CourseModule(first, moduleB, 2L));
        persist(new CourseModule(first, moduleA, 1L));

        SubModule subA2 = persist(new SubModule("Sub A2", moduleA, 2L));
        SubModule subA1 = persist(new SubModule("Sub A1", moduleA, 1L));
        SubModule subB1 = persist(new SubModule("Sub B1", moduleB, 1L));
        SubModule subSecond = subModuleIn(second, "Sub second");

        persist(new Codelab("second course", subSecond, 1L));
        persist(new Codelab("B1-1", subB1, 1L));
        persist(new Codelab("A2-1", subA2, 1L));
        persist(new Codelab("A1-2", subA1, 2L));
        persist(new Codelab("A1-1", subA1, 1L));
        flushAndClear();

        List<Codelab> result = codelabRepository.findAllBySchoolClassId(java.getId());

        assertThat(result).extracting(Codelab::getName)
                          .containsExactly("A1-1", "A1-2", "A2-1", "B1-1", "second course");
    }

    @Test
    void findAllBySchoolClassId_ignoresCodelabsOfOtherClasses() {
        SchoolClass java = persistClass("Java");
        SchoolClass dotnet = persistClass(".NET");
        Course javaCourse = persist(new Course("Java course"));
        Course dotnetCourse = persist(new Course(".NET course"));
        persist(new SchoolClassCourse(java, javaCourse, 1L));
        persist(new SchoolClassCourse(dotnet, dotnetCourse, 1L));
        persist(new Codelab("Java lab", subModuleIn(javaCourse, "Java sub"), 1L));
        persist(new Codelab(".NET lab", subModuleIn(dotnetCourse, ".NET sub"), 1L));
        flushAndClear();

        assertThat(codelabRepository.findAllBySchoolClassId(java.getId()))
                .extracting(Codelab::getName).containsExactly("Java lab");
    }

    @Test
    void findAllBySchoolClassId_ignoresUnassignedCodelabs() {
        SchoolClass java = persistClass("Java");
        Course basics = persist(new Course("Basics"));
        persist(new SchoolClassCourse(java, basics, 1L));
        persist(new Codelab("Assigned", subModuleIn(basics, "Variables"), 1L));
        persist(new Codelab("Unassigned", null, null));
        flushAndClear();

        assertThat(codelabRepository.findAllBySchoolClassId(java.getId()))
                .extracting(Codelab::getName).containsExactly("Assigned");
    }

    @Test
    void findAllBySchoolClassId_classWithoutCourses_returnsEmptyList() {
        SchoolClass empty = persistClass("Empty");
        flushAndClear();

        assertThat(codelabRepository.findAllBySchoolClassId(empty.getId())).isEmpty();
    }

    @Test
    void findAllBySchoolClassId_unknownClass_returnsEmptyList() {
        assertThat(codelabRepository.findAllBySchoolClassId(999_999L)).isEmpty();
    }

    // ---------- helpers ----------

    private <T> T persist(T entity) {
        entityManager.persist(entity);
        return entity;
    }

    private SchoolClass persistClass(String name) {
        return persist(new SchoolClass(name, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 6, 1), new HashSet<>()));
    }

    /** Creates a module at position 1 of the course, with one sub-module at position 1. */
    private SubModule subModuleIn(Course course, String subModuleName) {
        LearningModule module = persist(new LearningModule(course.getName() + " module"));
        persist(new CourseModule(course, module, 1L));
        return persist(new SubModule(subModuleName, module, 1L));
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
