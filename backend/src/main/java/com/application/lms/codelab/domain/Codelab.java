package com.application.lms.codelab.domain;

import com.application.lms.learningModule.domain.LearningModule;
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
    private Integer position;

    protected Codelab() {
    }

    public Codelab(Long id, String name, SubModule subModule, Integer position) {
        this.id = id;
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

    public Integer getPosition() {
        return position;
    }
}
