package com.application.lms.user.domain;

import com.application.lms.schoolClass.domain.SchoolClass;
import jakarta.persistence.*;

import java.util.Set;

@Entity
@Table(name = "APP_USER")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "KEYCLOAK_ID")
    private String keycloakId;

    @Column(name = "EMAIL")
    private String email;

    @Column(name = "DISPLAY_NAME")
    private String displayName;

    @ManyToMany(mappedBy = "coaches")
    private Set<SchoolClass> classesCoached;

    protected User() {
    }

    public User(Long id, String keycloakId, String email, String displayName) {
        this.id = id;
        this.keycloakId = keycloakId;
        this.email = email;
        this.displayName = displayName;
    }

    public User(Long id, String keycloakId, String email, String displayName, Set<SchoolClass> classesCoached) {
        this.id = id;
        this.keycloakId = keycloakId;
        this.email = email;
        this.displayName = displayName;
        this.classesCoached = classesCoached;
    }

    public User(String keycloakId, String email, String displayName) {
        this.keycloakId = keycloakId;
        this.email = email;
        this.displayName = displayName;
    }

    public User(String keycloakId, String email, String displayName, Set<SchoolClass> classesCoached) {
        this.keycloakId = keycloakId;
        this.email = email;
        this.displayName = displayName;
        this.classesCoached = classesCoached;
    }

    public void changeDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public void changeEmail(String email) {
        this.email = email;
    }

    public Long getId() {
        return id;
    }

    public String getKeycloakId() {
        return keycloakId;
    }

    public String getEmail() {
        return email;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Set<SchoolClass> getClassesCoached() {
        return classesCoached;
    }


}
