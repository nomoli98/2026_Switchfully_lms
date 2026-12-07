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
    private Integer position;

    protected SubModule() {
    }

    public SubModule(Long id, String name, LearningModule module, Integer position) {
        this.id = id;
        this.name = name;
        this.module = module;
        this.position = position;
    }

    public SubModule(String name) {
        this.name = name;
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

    public Integer getPosition() {
        return position;
    }

    public void changeName(String name) {
        this.name = name;
    }
}
