package com.application.lms.codelab.domain;

import com.application.lms.subModule.domain.SubModule;
import jakarta.persistence.*;

@Entity
@Table(name = "CODELAB")
public class Codelab {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "NAME")
    private String name;

    @ManyToOne
    @JoinColumn(name = "SUB_MODULE_ID")
    private SubModule subModule;

    @Column(name = "POSITION")
    private Long position;

    protected Codelab() {
    }

    public Codelab(String name, SubModule subModule, Long position) {
        this.name = name;
        this.subModule = subModule;
        this.position = position;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public SubModule getSubModule() {
        return subModule;
    }

    public Long getPosition() {
        return position;
    }

    public void changeName(String name) {
        this.name = name;
    }

    /** Attaches this item to a parent, at the given position. */
    public void assignTo(SubModule subModule, Long position) {
        this.subModule = subModule;
        this.position = position;
    }

    /** Detaches this item from its parent: it becomes unassigned (no parent, no position). */
    public void unassign() {
        this.subModule = null;
        this.position = null;
    }

    public void moveTo(Long position) {
        this.position = position;
    }
}
