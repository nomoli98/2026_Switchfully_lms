package com.application.lms.courseModule.domain;

import com.application.lms.course.domain.Course;
import com.application.lms.learningModule.domain.LearningModule;
import jakarta.persistence.*;

@Entity
@Table(name = "COURSE_MODULE")
public class CourseModule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @ManyToOne
    @JoinColumn(name = "COURSE_ID")
    private Course course;

    @ManyToOne
    @JoinColumn(name = "MODULE_ID")
    private LearningModule learningModule;

    @Column(name = "POSITION")
    private Long position;

    protected CourseModule() {
    }

    public CourseModule(Course course, LearningModule learningModule, Long position) {
        this.course = course;
        this.learningModule = learningModule;
        this.position = position;
    }

    public Long getId() {
        return id;
    }

    public Course getCourse() {
        return course;
    }

    public LearningModule getLearningModule() {
        return learningModule;
    }

    public Long getPosition() {
        return position;
    }

    public void moveTo(Long newPosition) {
        if (newPosition == null || newPosition < 1) {
            throw new IllegalArgumentException("Position must be 1 or more");
        }
        this.position = newPosition;
    }
}
