package com.application.lms.subModule.domain;

import com.application.lms.learningModule.domain.LearningModule;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SubModuleTest {

    private static final LearningModule BASICS = new LearningModule("Basics");

    @Test
    void constructor_setsNameModuleAndPosition() {
        SubModule subModule = new SubModule("Variables", BASICS, 3L);

        assertThat(subModule.getName()).isEqualTo("Variables");
        assertThat(subModule.getModule()).isSameAs(BASICS);
        assertThat(subModule.getPosition()).isEqualTo(3L);
    }

    @Test
    void constructor_leavesIdEmpty_soTheDatabaseCanGenerateIt() {
        SubModule subModule = new SubModule("Variables", BASICS, 1L);

        assertThat(subModule.getId()).isNull();
    }

    @Test
    void changeName_replacesTheName() {
        SubModule subModule = new SubModule("Variables", BASICS, 1L);

        subModule.changeName("Constants");

        assertThat(subModule.getName()).isEqualTo("Constants");
    }

    @Test
    void changeName_keepsModuleAndPosition() {
        SubModule subModule = new SubModule("Variables", BASICS, 2L);

        subModule.changeName("Constants");

        assertThat(subModule.getModule()).isSameAs(BASICS);
        assertThat(subModule.getPosition()).isEqualTo(2L);
    }
}