package com.application.lms.learningModule.mapper;

import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.learningModule.dtos.LearningModuleResponseDto;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LearningModuleMapperTest {

    private final LearningModuleMapper mapper = new LearningModuleMapper();

    @Test
    void toDto_list_mapsEveryModuleAndKeepsTheOrder() {
        List<LearningModuleResponseDto> result = mapper.toDto(List.of(
                moduleWithId(2L, "OOP"),
                moduleWithId(1L, "Basics")));

        assertThat(result).containsExactly(
                new LearningModuleResponseDto(2L, "OOP"),
                new LearningModuleResponseDto(1L, "Basics"));
    }

    @Test
    void toDto_emptyList_returnsAnEmptyList() {
        assertThat(mapper.toDto(List.<LearningModule>of())).isEmpty();
    }

    private static LearningModule moduleWithId(Long id, String name) {
        LearningModule module = new LearningModule(name);
        ReflectionTestUtils.setField(module, "id", id);
        return module;
    }
}