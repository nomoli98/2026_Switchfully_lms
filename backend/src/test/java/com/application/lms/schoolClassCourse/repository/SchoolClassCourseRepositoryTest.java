package com.application.lms.schoolClassCourse.repository;

import com.application.lms.course.domain.Course;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClassCourse.domain.SchoolClassCourse;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class SchoolClassCourseRepositoryTest {

    @Autowired
    private SchoolClassCourseRepository schoolClassCourseRepository;

    @Autowired
    private EntityManager entityManager;

    // ---------- getAllByClassesId ----------

    @Test
    void getAllByClassesId_returnsOnlyCoursesOfThatClass() {
        Course java = persistCourse("Java");
        Course angular = persistCourse("Angular");
        Course dotnet = persistCourse("C#");
        SchoolClass javaClass = persistClass("Java Fall 2026");
        SchoolClass dotnetClass = persistClass(".NET Fall 2026");
        link(javaClass, java, 1L);
        link(javaClass, angular, 2L);
        link(dotnetClass, dotnet, 1L);
        flushAndClear();

        List<Course> courses = schoolClassCourseRepository.getAllByClassesId(javaClass.getId());

        assertThat(courses).extracting(Course::getName).containsExactlyInAnyOrder("Java", "Angular");
    }

    @Test
    void getAllByClassesId_returnsCoursesSortedByPosition() {
        SchoolClass schoolClass = persistClass("Java Fall 2026");
        link(schoolClass, persistCourse("Third"), 3L);
        link(schoolClass, persistCourse("First"), 1L);
        link(schoolClass, persistCourse("Second"), 2L);
        flushAndClear();

        assertThat(schoolClassCourseRepository.getAllByClassesId(schoolClass.getId()))
                .extracting(Course::getName)
                .containsExactly("First", "Second", "Third");
    }

    @Test
    void getAllByClassesId_courseSharedByTwoClasses_isReturnedForBoth() {
        Course sql = persistCourse("SQL");
        SchoolClass first = persistClass("Java");
        SchoolClass second = persistClass(".NET");
        link(first, sql, 1L);
        link(second, sql, 1L);
        flushAndClear();

        assertThat(schoolClassCourseRepository.getAllByClassesId(first.getId()))
                .extracting(Course::getName).containsExactly("SQL");
        assertThat(schoolClassCourseRepository.getAllByClassesId(second.getId()))
                .extracting(Course::getName).containsExactly("SQL");
    }

    @Test
    void getAllByClassesId_classWithoutCourses_returnsEmptyList() {
        persistCourse("Unused");
        SchoolClass empty = persistClass("Empty");
        flushAndClear();

        assertThat(schoolClassCourseRepository.getAllByClassesId(empty.getId())).isEmpty();
    }

    @Test
    void getAllByClassesId_unknownClass_returnsEmptyList() {
        assertThat(schoolClassCourseRepository.getAllByClassesId(999_999L)).isEmpty();
    }

    // ---------- countByClasses_Id ----------

    @Test
    void countByClasses_Id_countsOnlyCoursesOfThatClass() {
        SchoolClass javaClass = persistClass("Java");
        SchoolClass dotnetClass = persistClass(".NET");
        link(javaClass, persistCourse("Java"), 1L);
        link(javaClass, persistCourse("Angular"), 2L);
        link(dotnetClass, persistCourse("C#"), 1L);
        flushAndClear();

        assertThat(schoolClassCourseRepository.countByClasses_Id(javaClass.getId())).isEqualTo(2L);
        assertThat(schoolClassCourseRepository.countByClasses_Id(dotnetClass.getId())).isEqualTo(1L);
    }

    @Test
    void countByClasses_Id_classWithoutCourses_returnsZero() {
        SchoolClass empty = persistClass("Empty");
        flushAndClear();

        assertThat(schoolClassCourseRepository.countByClasses_Id(empty.getId())).isZero();
    }

    // ---------- saving a link ----------

    @Test
    void save_storesClassCourseAndPosition() {
        SchoolClass schoolClass = persistClass("Java");
        Course java = persistCourse("Java");

        SchoolClassCourse saved = schoolClassCourseRepository.save(new SchoolClassCourse(schoolClass, java, 4L));
        flushAndClear();

        SchoolClassCourse loaded = schoolClassCourseRepository.findById(saved.getId()).orElseThrow();
        assertThat(loaded.getClasses().getId()).isEqualTo(schoolClass.getId());
        assertThat(loaded.getCourses().getId()).isEqualTo(java.getId());
        assertThat(loaded.getPosition()).isEqualTo(4L);
    }

    // ---------- helpers ----------

    private Course persistCourse(String name) {
        Course course = new Course(name);
        entityManager.persist(course);
        return course;
    }

    private SchoolClass persistClass(String name) {
        SchoolClass schoolClass = new SchoolClass(name, LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 31),
                                                  new HashSet<>());
        entityManager.persist(schoolClass);
        return schoolClass;
    }

    private void link(SchoolClass schoolClass, Course course, Long position) {
        entityManager.persist(new SchoolClassCourse(schoolClass, course, position));
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
