package com.application.lms.classEnrollment.domain;

import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.user.domain.User;
import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "CLASS_ENROLLMENT")
public class ClassEnrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @ManyToOne
    @JoinColumn(name = "STUDENT_ID")
    private User student;

    @ManyToOne
    @JoinColumn(name = "CLASS_ID")
    private SchoolClass schoolClass;

    @Column(name = "JOINED_AT")
    private LocalDate joinedAt;

    @Column(name = "LEFT_AT")
    private LocalDate leftAt;

    /** Average of the student when the class ended, null while it has not been saved yet. */
    @Column(name = "FINAL_AVERAGE")
    private Integer finalAverage;

    protected ClassEnrollment() {
    }

    public ClassEnrollment(User student, SchoolClass schoolClass, LocalDate joinedAt, LocalDate leftAt) {
        this.student = student;
        this.schoolClass = schoolClass;
        this.joinedAt = joinedAt;
        this.leftAt = leftAt;
    }

    public void leave(LocalDate leftAt) {
        this.leftAt = leftAt;
    }

    public Long getId() {
        return id;
    }

    public User getStudent() {
        return student;
    }

    public SchoolClass getSchoolClass() {
        return schoolClass;
    }

    public LocalDate getJoinedAt() {
        return joinedAt;
    }

    public LocalDate getLeftAt() {
        return leftAt;
    }

    public Integer getFinalAverage() {
        return finalAverage;
    }

    /** Saves the final average once: later changes to the courses no longer affect it. */
    public void saveFinalAverage(int finalAverage) {
        if (this.finalAverage == null) {
            this.finalAverage = finalAverage;
        }
    }
}
