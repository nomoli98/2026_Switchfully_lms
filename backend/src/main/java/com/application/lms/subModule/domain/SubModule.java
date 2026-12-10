package com.application.lms.subModule.domain;

import com.application.lms.learningModule.domain.LearningModule;
import jakarta.persistence.*;

@Entity
@Table(name = "SUB_MODULE")
public class SubModule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "NAME")
    private String name;

    @ManyToOne
    @JoinColumn(name = "MODULE_ID")
    private LearningModule module;

    @Column(name = "POSITION")
    private Long position;

    protected SubModule() {
    }

    public SubModule(String name, LearningModule module, Long position) {
        this.name = name;
        this.module = module;
        this.position = position;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public LearningModule getModule() {
        return module;
    }

    public Long getPosition() {
        return position;
    }

    public void changeName(String name) {
        this.name = name;
    }

    /** Attaches this item to a parent, at the given position. */
    public void assignTo(LearningModule module, Long position) {
        this.module = module;
        this.position = position;
    }

    /** Detaches this item from its parent: it becomes unassigned (no parent, no position). */
    public void unassign() {
        this.module = null;
        this.position = null;
    }

    public void moveTo(Long position) {
        this.position = position;
    }
}
