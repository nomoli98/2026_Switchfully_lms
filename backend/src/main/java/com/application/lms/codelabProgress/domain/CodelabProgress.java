package com.application.lms.codelabProgress.domain;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.codelab.domain.Codelab;
import com.application.lms.user.domain.User;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "CODELAB_PROGRESS")
public class CodelabProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @ManyToOne
    @JoinColumn(name = "ENROLLMENT_ID")
    private ClassEnrollment classEnrollment;

    @ManyToOne
    @JoinColumn(name = "CODELAB_ID")
    private Codelab codelab;

    @Column(name = "STATUS")
    private String Status;

    @Column(name = "UPDATED_AT")
    private LocalDateTime updatedAt;

    protected CodelabProgress() {
    }

    public CodelabProgress(Long id, ClassEnrollment classEnrollment, Codelab codelab, String status, LocalDateTime updatedAt) {
        this.id = id;
        this.classEnrollment = classEnrollment;
        this.codelab = codelab;
        Status = status;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public ClassEnrollment getClassEnrollment() {
        return classEnrollment;
    }

    public Codelab getCodelab() {
        return codelab;
    }

    public String getStatus() {
        return Status;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
