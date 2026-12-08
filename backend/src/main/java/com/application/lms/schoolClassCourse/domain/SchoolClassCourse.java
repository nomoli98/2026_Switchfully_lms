package com.application.lms.schoolClassCourse.domain;

import com.application.lms.course.domain.Course;
import com.application.lms.schoolClass.domain.SchoolClass;
import jakarta.persistence.*;

@Entity
@Table(name = "CLASS_COURSE")
public class SchoolClassCourse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @ManyToOne
    @JoinColumn(name = "CLASS_ID")
    private SchoolClass classes;

    @ManyToOne
    @JoinColumn(name = "COURSE_ID")
    private Course courses;

    @Column(name = "POSITION")
    private Long position;

    public SchoolClassCourse() {
    }

    public SchoolClassCourse(SchoolClass classes, Course courses, Long position) {
        this.classes = classes;
        this.courses = courses;
        this.position = position;
    }

    public Long getId() {
        return id;
    }

    public SchoolClass getClasses() {
        return classes;
    }

    public Course getCourses() {
        return courses;
    }

    public Long getPosition() {
        return position;
    }
}
