package com.application.lms.schoolClass.domain;

import com.application.lms.user.domain.User;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "SCHOOL_CLASS")
public class SchoolClass {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "NAME")
    private String name;

    @Column(name = "START_DATE")
    private LocalDate startDate;

    @Column(name = "END_DATE")
    private LocalDate endDate;

    @ManyToMany
    @JoinTable(name = "CLASS_COACH",
               joinColumns = @JoinColumn(name = "CLASS_ID"),
               inverseJoinColumns = @JoinColumn(name = "COACH_ID"))
    private Set<User> coaches;

    protected SchoolClass() {
    }

    public SchoolClass(String name,
                       LocalDate startDate,
                       LocalDate endDate,
                       Set<User> coaches) {
        this.name = name;
        this.startDate = startDate;
        this.endDate = endDate;
        this.coaches = new HashSet<>(coaches);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public Set<User> getCoaches() {
        return coaches;
    }

    public void changeName(String name) {
        this.name = name;
    }

    /** True from the start date up to and including the end date. */
    public boolean isRunningOn(LocalDate date) {
        return !date.isBefore(startDate) && !date.isAfter(endDate);
    }

    public boolean isCoachedBy(String keycloakId) {
        return coaches.stream()
                .anyMatch(coach -> coach.getKeycloakId().equals(keycloakId)); }

    public void addCoach(User coach) {
        coaches.add(coach);
    }

    public void removeCoach(User coach) {
        coaches.remove(coach);
    }

}
