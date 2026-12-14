package com.application.lms.codelabProgress.domain;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.codelab.domain.Codelab;
import jakarta.persistence.*;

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

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS")
    private CodelabProgressStatusEnum status;

    @Column(name = "UPDATED_AT")
    private LocalDateTime updatedAt;

    protected CodelabProgress() {
    }

    public CodelabProgress(ClassEnrollment classEnrollment, Codelab codelab, CodelabProgressStatusEnum status, LocalDateTime updatedAt) {
        this.classEnrollment = classEnrollment;
        this.codelab = codelab;
        this.status = status;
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

    public CodelabProgressStatusEnum getStatus() {
        return status;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void changeStatus(CodelabProgressStatusEnum status, LocalDateTime updatedAt){
        this.status = status;
        this.updatedAt = updatedAt;
    }

    public boolean belongsTo(String studentKeycloakId) {
        return classEnrollment.getStudent().getKeycloakId().equals(studentKeycloakId);
    }
}
