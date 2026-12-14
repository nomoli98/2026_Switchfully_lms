package com.application.lms.codelabComment.domain;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.codelab.domain.Codelab;
import com.application.lms.user.domain.User;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "CODELAB_COMMENT")
public class CodelabComment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @ManyToOne
    @JoinColumn(name = "CODELAB_ID")
    private Codelab codelab;

    @ManyToOne
    @JoinColumn(name = "ENROLLMENT_ID")
    private ClassEnrollment classEnrollment;

    @ManyToOne
    @JoinColumn(name = "AUTHOR_ID")
    private User author;

    @Column(name = "CONTENT")
    private String content;

    @Column(name = "CREATED_AT")
    private LocalDateTime createdAt;

    @Column(name = "UPDATED_AT")
    private LocalDateTime updatedAt;

    @Column(name = "READ")
    private boolean read;

    protected CodelabComment() {
    }

    public CodelabComment(Long id,
                          Codelab codelab,
                          ClassEnrollment classEnrollment,
                          User author,
                          String content,
                          LocalDateTime createdAt,
                          LocalDateTime updatedAt) {
        this.id = id;
        this.codelab = codelab;
        this.classEnrollment = classEnrollment;
        this.author = author;
        this.content = content;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.read = false;
    }

    public CodelabComment(Codelab codelab,
                          ClassEnrollment classEnrollment,
                          User author,
                          String content,
                          LocalDateTime createdAt) {
        this(null, codelab, classEnrollment, author, content, createdAt, null);
    }

    public boolean isWrittenByStudent() {
        return author.getId().equals(classEnrollment.getStudent().getId());
    }

    public void markAsRead() {
        this.read = true;
    }

    public Long getId() {
        return id;
    }

    public Codelab getCodelab() {
        return codelab;
    }

    public ClassEnrollment getClassEnrollment() {
        return classEnrollment;
    }

    public User getAuthor() {
        return author;
    }

    public String getContent() {
        return content;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public boolean isRead() {
        return read;
    }
}