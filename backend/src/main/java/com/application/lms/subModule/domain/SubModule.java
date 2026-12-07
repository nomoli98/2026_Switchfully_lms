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
}
