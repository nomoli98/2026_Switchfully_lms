package com.application.lms.schoolClassCourse.repository;

import com.application.lms.course.domain.Course;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClassCourse.domain.SchoolClassCourse;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

    // ---------- existsByClasses_IdAndCourses_Id ----------

    @Test
    void existsByClasses_IdAndCourses_Id_linkedCourse_returnsTrue() {
        SchoolClass schoolClass = persistClass("Java");
        Course java = persistCourse("Java");
        link(schoolClass, java, 1L);
        flushAndClear();

        assertThat(schoolClassCourseRepository.existsByClasses_IdAndCourses_Id(schoolClass.getId(), java.getId()))
                .isTrue();
    }

    @Test
    void existsByClasses_IdAndCourses_Id_courseLinkedToOtherClassOnly_returnsFalse() {
        SchoolClass javaClass = persistClass("Java");
        SchoolClass dotnetClass = persistClass(".NET");
        Course sql = persistCourse("SQL");
        link(dotnetClass, sql, 1L);
        flushAndClear();

        assertThat(schoolClassCourseRepository.existsByClasses_IdAndCourses_Id(javaClass.getId(), sql.getId()))
                .isFalse();
    }

    @Test
    void existsByClasses_IdAndCourses_Id_unknownIds_returnsFalse() {
        assertThat(schoolClassCourseRepository.existsByClasses_IdAndCourses_Id(999_999L, 999_999L)).isFalse();
    }

    // ---------- findByClasses_IdAndCourses_Id ----------

    @Test
    void findByClasses_IdAndCourses_Id_returnsTheMatchingLink() {
        SchoolClass schoolClass = persistClass("Java");
        Course java = persistCourse("Java");
        Course angular = persistCourse("Angular");
        link(schoolClass, java, 1L);
        link(schoolClass, angular, 2L);
        flushAndClear();

        SchoolClassCourse found = schoolClassCourseRepository.findByClasses_IdAndCourses_Id(schoolClass.getId(),
                                                                                             angular.getId());

        assertThat(found.getClasses().getId()).isEqualTo(schoolClass.getId());
        assertThat(found.getCourses().getId()).isEqualTo(angular.getId());
        assertThat(found.getPosition()).isEqualTo(2L);
    }

    @Test
    void findByClasses_IdAndCourses_Id_notLinked_returnsNull() {
        SchoolClass schoolClass = persistClass("Java");
        Course java = persistCourse("Java");
        flushAndClear();

        assertThat(schoolClassCourseRepository.findByClasses_IdAndCourses_Id(schoolClass.getId(), java.getId()))
                .isNull();
    }

    // ---------- findMaxPosition ----------

    @Test
    void findMaxPosition_returnsHighestPositionOfThatClass() {
        SchoolClass javaClass = persistClass("Java");
        SchoolClass dotnetClass = persistClass(".NET");
        link(javaClass, persistCourse("Java"), 1L);
        link(javaClass, persistCourse("Angular"), 7L);
        link(javaClass, persistCourse("SQL"), 3L);
        link(dotnetClass, persistCourse("C#"), 20L);
        flushAndClear();

        assertThat(schoolClassCourseRepository.findMaxPosition(javaClass.getId())).isEqualTo(7L);
    }

    @Test
    void findMaxPosition_classWithoutCourses_returnsZero() {
        SchoolClass empty = persistClass("Empty");
        flushAndClear();

        assertThat(schoolClassCourseRepository.findMaxPosition(empty.getId())).isZero();
    }

    @Test
    void findMaxPosition_unknownClass_returnsZero() {
        assertThat(schoolClassCourseRepository.findMaxPosition(999_999L)).isZero();
    }

    // ---------- findAllNotLinkedToClass ----------

    @Test
    void findAllNotLinkedToClass_returnsOnlyCoursesNotLinkedToThatClass() {
        SchoolClass schoolClass = persistClass("Java");
        link(schoolClass, persistCourse("Java"), 1L);
        persistCourse("Angular");
        persistCourse("SQL");
        flushAndClear();

        assertThat(schoolClassCourseRepository.findAllNotLinkedToClass(schoolClass.getId()))
                .extracting(Course::getName)
                .containsExactlyInAnyOrder("Angular", "SQL");
    }

    @Test
    void findAllNotLinkedToClass_returnsCoursesSortedByName() {
        SchoolClass schoolClass = persistClass("Empty");
        persistCourse("Spring");
        persistCourse("Angular");
        persistCourse("Java");
        flushAndClear();

        assertThat(schoolClassCourseRepository.findAllNotLinkedToClass(schoolClass.getId()))
                .extracting(Course::getName)
                .containsExactly("Angular", "Java", "Spring");
    }

    @Test
    void findAllNotLinkedToClass_courseLinkedToOtherClass_isIncluded() {
        SchoolClass javaClass = persistClass("Java");
        SchoolClass dotnetClass = persistClass(".NET");
        link(dotnetClass, persistCourse("SQL"), 1L);
        flushAndClear();

        assertThat(schoolClassCourseRepository.findAllNotLinkedToClass(javaClass.getId()))
                .extracting(Course::getName)
                .containsExactly("SQL");
    }

    @Test
    void findAllNotLinkedToClass_everyCourseLinked_returnsEmptyList() {
        SchoolClass schoolClass = persistClass("Java");
        link(schoolClass, persistCourse("Java"), 1L);
        link(schoolClass, persistCourse("SQL"), 2L);
        flushAndClear();

        assertThat(schoolClassCourseRepository.findAllNotLinkedToClass(schoolClass.getId())).isEmpty();
    }

    // ---------- database constraints ----------

    @Test
    void save_sameCourseTwiceInOneClass_isRejectedByUniqueConstraint() {
        SchoolClass schoolClass = persistClass("Java");
        Course java = persistCourse("Java");
        link(schoolClass, java, 1L);
        flushAndClear();

        assertThatThrownBy(() -> {
            schoolClassCourseRepository.save(new SchoolClassCourse(entityManager.find(SchoolClass.class, schoolClass.getId()),
                                                                    entityManager.find(Course.class, java.getId()),
                                                                    2L));
            entityManager.flush();
        }).hasRootCauseInstanceOf(SQLIntegrityConstraintViolationException.class);
    }

    // ---------- deleting a link ----------

    @Test
    void delete_removesOnlyTheLink_notTheClassOrCourse() {
        SchoolClass schoolClass = persistClass("Java");
        Course java = persistCourse("Java");
        link(schoolClass, java, 1L);
        flushAndClear();

        schoolClassCourseRepository.delete(
                schoolClassCourseRepository.findByClasses_IdAndCourses_Id(schoolClass.getId(), java.getId()));
        flushAndClear();

        assertThat(schoolClassCourseRepository.countByClasses_Id(schoolClass.getId())).isZero();
        assertThat(entityManager.find(SchoolClass.class, schoolClass.getId())).isNotNull();
        assertThat(entityManager.find(Course.class, java.getId())).isNotNull();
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
