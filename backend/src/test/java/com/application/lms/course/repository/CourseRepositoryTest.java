package com.application.lms.course.repository;

import com.application.lms.course.domain.Course;
import com.application.lms.schoolClass.domain.SchoolClass;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class CourseRepositoryTest {

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void save_assignsIdAndStoresName() {
        Course saved = courseRepository.save(new Course("Java"));
        flushAndClear();

        assertThat(saved.getId()).isNotNull();
        assertThat(courseRepository.findById(saved.getId()))
                .get()
                .extracting(Course::getName)
                .isEqualTo("Java");
    }

    @Test
    void getAllByClassesId_returnsOnlyCoursesOfThatClass() {
        Course java = persistCourse("Java");
        Course angular = persistCourse("Angular");
        Course dotnet = persistCourse("C#");
        SchoolClass javaClass = persistClass("Java Fall 2026", Set.of(java, angular));
        persistClass(".NET Fall 2026", Set.of(dotnet));
        flushAndClear();

        List<Course> courses = courseRepository.getAllByClassesId(javaClass.getId());

        assertThat(courses).extracting(Course::getName)
                           .containsExactlyInAnyOrder("Java", "Angular");
    }

    @Test
    void getAllByClassesId_courseSharedByTwoClasses_isReturnedForBoth() {
        Course sql = persistCourse("SQL");
        SchoolClass first = persistClass("Java", Set.of(sql));
        SchoolClass second = persistClass(".NET", Set.of(sql));
        flushAndClear();

        assertThat(courseRepository.getAllByClassesId(first.getId())).extracting(Course::getName)
                                                                     .containsExactly("SQL");
        assertThat(courseRepository.getAllByClassesId(second.getId())).extracting(Course::getName)
                                                                      .containsExactly("SQL");
    }

    @Test
    void getAllByClassesId_classWithoutCourses_returnsEmptyList() {
        persistCourse("Unused");
        SchoolClass empty = persistClass("Empty", Set.of());
        flushAndClear();

        assertThat(courseRepository.getAllByClassesId(empty.getId())).isEmpty();
    }

    @Test
    void getAllByClassesId_unknownClass_returnsEmptyList() {
        assertThat(courseRepository.getAllByClassesId(999_999L)).isEmpty();
    }

    @Test
    void loadedCourse_knowsWhichClassesItBelongsTo() {
        Course java = persistCourse("Java");
        SchoolClass schoolClass = persistClass("Java Fall 2026", Set.of(java));
        flushAndClear();

        Course loaded = courseRepository.findById(java.getId()).orElseThrow();

        assertThat(loaded.getClasses()).extracting(SchoolClass::getId)
                                       .containsExactly(schoolClass.getId());
    }

    private Course persistCourse(String name) {
        Course course = new Course(name);
        entityManager.persist(course);
        return course;
    }

    private SchoolClass persistClass(String name, Set<Course> courses) {
        SchoolClass schoolClass = new SchoolClass(name,
                                                  LocalDate.of(2026, 9, 1),
                                                  LocalDate.of(2027, 1, 31),
                                                  new HashSet<>(),
                                                  new HashSet<>(courses));
        entityManager.persist(schoolClass);
        return schoolClass;
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
