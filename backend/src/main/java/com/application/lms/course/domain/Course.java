package com.application.lms.course.domain;

import com.application.lms.schoolClass.domain.SchoolClass;
import jakarta.persistence.*;

import java.util.Set;

@Entity
@Table(name = "COURSE")
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "NAME")
    private String name;

    @ManyToMany(mappedBy = "classCourses")
    private Set<SchoolClass> classes;

    protected Course() {
    }

    public Course(String name) {
        this.name = name;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Set<SchoolClass> getClasses() {
        return classes;
    }

    public void changeName(String name) {
        this.name = name;
    }
}
