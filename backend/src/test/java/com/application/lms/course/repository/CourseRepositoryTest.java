package com.application.lms.course.repository;

import com.application.lms.course.domain.Course;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

// The "courses of a class" queries moved to SchoolClassCourseRepositoryTest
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

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
