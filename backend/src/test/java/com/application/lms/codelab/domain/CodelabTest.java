package com.application.lms.codelab.domain;

import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.subModule.domain.SubModule;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CodelabTest {

    private static final SubModule VARIABLES = new SubModule("Variables", new LearningModule("Basics"), 1L);

    @Test
    void constructor_storesNameSubModuleAndPosition() {
        Codelab codelab = new Codelab("Hello world", VARIABLES, 2L);

        assertThat(codelab.getId()).isNull();
        assertThat(codelab.getName()).isEqualTo("Hello world");
        assertThat(codelab.getSubModule()).isSameAs(VARIABLES);
        assertThat(codelab.getPosition()).isEqualTo(2L);
    }

    @Test
    void constructor_allowsACodelabWithoutSubModuleOrPosition() {
        Codelab codelab = new Codelab("Hello world", null, null);

        assertThat(codelab.getSubModule()).isNull();
        assertThat(codelab.getPosition()).isNull();
    }

    @Test
    void changeName_replacesTheName() {
        Codelab codelab = new Codelab("Hello world", VARIABLES, 1L);

        codelab.changeName("Hello Java");

        assertThat(codelab.getName()).isEqualTo("Hello Java");
    }

    @Test
    void changeName_keepsSubModuleAndPosition() {
        Codelab codelab = new Codelab("Hello world", VARIABLES, 3L);

        codelab.changeName("Hello Java");

        assertThat(codelab.getSubModule()).isSameAs(VARIABLES);
        assertThat(codelab.getPosition()).isEqualTo(3L);
    }
}