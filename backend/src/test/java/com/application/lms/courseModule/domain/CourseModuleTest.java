package com.application.lms.courseModule.domain;

import com.application.lms.course.domain.Course;
import com.application.lms.learningModule.domain.LearningModule;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CourseModuleTest {

    private static final Course JAVA = new Course("Java");
    private static final LearningModule BASICS = new LearningModule("Basics");

    @Test
    void constructor_keepsCourseModuleAndPosition() {
        CourseModule courseModule = new CourseModule(JAVA, BASICS, 2L);

        assertThat(courseModule.getCourse()).isSameAs(JAVA);
        assertThat(courseModule.getLearningModule()).isSameAs(BASICS);
        assertThat(courseModule.getPosition()).isEqualTo(2L);
    }

    @Test
    void moveTo_changesThePosition() {
        CourseModule courseModule = new CourseModule(JAVA, BASICS, 3L);

        courseModule.moveTo(2L);

        assertThat(courseModule.getPosition()).isEqualTo(2L);
    }

    @Test
    void moveTo_zero_isRejected() {
        CourseModule courseModule = new CourseModule(JAVA, BASICS, 3L);

        assertThatThrownBy(() -> courseModule.moveTo(0L))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(courseModule.getPosition()).isEqualTo(3L);
    }

    @Test
    void moveTo_null_isRejected() {
        CourseModule courseModule = new CourseModule(JAVA, BASICS, 3L);

        assertThatThrownBy(() -> courseModule.moveTo(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void newCourseModule_hasNoIdUntilItIsSaved() {
        assertThat(new CourseModule(JAVA, BASICS, 1L).getId()).isNull();
    }
}