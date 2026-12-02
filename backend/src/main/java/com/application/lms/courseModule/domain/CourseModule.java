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
    private Integer position;

    protected CourseModule() {
    }

    public CourseModule(Long id, Course course, LearningModule learningModule, Integer position) {
        this.id = id;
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

    public Integer getPosition() {
        return position;
    }
}
