package com.application.lms.courseModule.repository;

import com.application.lms.course.domain.Course;
import com.application.lms.courseModule.domain.CourseModule;
import com.application.lms.learningModule.domain.LearningModule;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class CourseModuleRepositoryTest {

    @Autowired
    private CourseModuleRepository courseModuleRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void findAllByCourse_IdOrderByPositionAsc_sortsByPositionWhateverTheInsertionOrder() {
        Course java = persist(new Course("Java"));
        LearningModule third = persist(new LearningModule("Third"));
        LearningModule first = persist(new LearningModule("First"));
        LearningModule second = persist(new LearningModule("Second"));
        persist(new CourseModule(java, third, 3L));
        persist(new CourseModule(java, first, 1L));
        persist(new CourseModule(java, second, 2L));
        flushAndClear();

        assertThat(courseModuleRepository.findAllByCourse_IdOrderByPositionAsc(java.getId()))
                .extracting(courseModule -> courseModule.getLearningModule().getName())
                .containsExactly("First", "Second", "Third");
    }

    @Test
    void findAllByCourse_IdOrderByPositionAsc_ignoresModulesOfOtherCourses() {
        Course java = persist(new Course("Java"));
        Course dotnet = persist(new Course(".NET"));
        persist(new CourseModule(java, persist(new LearningModule("Basics")), 1L));
        persist(new CourseModule(dotnet, persist(new LearningModule("LINQ")), 1L));
        flushAndClear();

        assertThat(courseModuleRepository.findAllByCourse_IdOrderByPositionAsc(java.getId()))
                .extracting(courseModule -> courseModule.getLearningModule().getName())
                .containsExactly("Basics");
    }

    @Test
    void existsByCourse_IdAndLearningModule_Id_isTrueOnlyForTheLinkedPair() {
        Course java = persist(new Course("Java"));
        Course dotnet = persist(new Course(".NET"));
        LearningModule basics = persist(new LearningModule("Basics"));
        persist(new CourseModule(java, basics, 1L));
        flushAndClear();

        assertThat(courseModuleRepository.existsByCourse_IdAndLearningModule_Id(java.getId(), basics.getId())).isTrue();
        assertThat(courseModuleRepository.existsByCourse_IdAndLearningModule_Id(dotnet.getId(), basics.getId())).isFalse();
    }

    @Test
    void findByCourse_IdAndLearningModule_Id_returnsTheLinkOrNothing() {
        Course java = persist(new Course("Java"));
        LearningModule basics = persist(new LearningModule("Basics"));
        LearningModule oop = persist(new LearningModule("OOP"));
        persist(new CourseModule(java, basics, 1L));
        flushAndClear();

        assertThat(courseModuleRepository.findByCourse_IdAndLearningModule_Id(java.getId(), basics.getId()))
                .get()
                .extracting(CourseModule::getPosition)
                .isEqualTo(1L);
        assertThat(courseModuleRepository.findByCourse_IdAndLearningModule_Id(java.getId(), oop.getId())).isEmpty();
    }

    private <T> T persist(T entity) {
        entityManager.persist(entity);
        return entity;
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}