package com.application.lms.learningModule.mcp;

import com.application.lms.learningModule.dtos.*;
import com.application.lms.learningModule.service.LearningModuleService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LearningModuleToolsTest {

    @Mock
    private LearningModuleService learningModuleService;

    @InjectMocks
    private LearningModuleTools tools;

    @Test
    void listLearningModules_usesListingWithCounts() {
        List<LearningModuleListingResponseDto> modules = List.of(new LearningModuleListingResponseDto(1L, "Streams", 4L));
        when(learningModuleService.getAllLearningModulesAsListing()).thenReturn(modules);

        assertThat(tools.listLearningModules()).isEqualTo(modules);
    }

    @Test
    void listModulesOfCourse_delegates() {
        List<LearningModuleSummaryResponseDto> modules = List.of(new LearningModuleSummaryResponseDto(1L, "Streams", 4L, 1L));
        when(learningModuleService.getAllLearningModulesByCourse(7L)).thenReturn(modules);

        assertThat(tools.listModulesOfCourse(7L)).isEqualTo(modules);
    }

    @Test
    void getLearningModule_delegates() {
        LearningModuleResponseDto module = new LearningModuleResponseDto(1L, "Streams");
        when(learningModuleService.getLearningModuleById(1L)).thenReturn(module);

        assertThat(tools.getLearningModule(1L)).isEqualTo(module);
    }

    @Test
    void createLearningModule_buildsRequestDto() {
        LearningModuleResponseDto module = new LearningModuleResponseDto(1L, "Streams");
        when(learningModuleService.createLearningModule(new LearningModuleRequestDto("Streams"))).thenReturn(module);

        assertThat(tools.createLearningModule("Streams")).isEqualTo(module);
    }

    @Test
    void renameLearningModule_buildsUpdateDto() {
        LearningModuleResponseDto module = new LearningModuleResponseDto(1L, "Java Streams");
        when(learningModuleService.updateLearningModule(1L, new UpdateLearningModuleNameRequestDto("Java Streams")))
                .thenReturn(module);

        assertThat(tools.renameLearningModule(1L, "Java Streams")).isEqualTo(module);
    }
}