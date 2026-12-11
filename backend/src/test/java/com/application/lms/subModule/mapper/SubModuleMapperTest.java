package com.application.lms.subModule.mapper;

import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.subModule.domain.SubModule;
import com.application.lms.subModule.dtos.SubModuleRequestDto;
import com.application.lms.subModule.dtos.SubModuleResponseDto;
import com.application.lms.subModule.dtos.SubModuleSummaryResponseDto;
import com.application.lms.subModule.dtos.SubModuleListingResponseDto;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class SubModuleMapperTest {

    private static final LearningModule BASICS = new LearningModule("Basics");

    private final SubModuleMapper mapper = new SubModuleMapper();

    @Test
    void toDto_mapsIdNameAndPosition() {
        SubModule subModule = subModuleWithId(7L, "Variables", 2L);

        SubModuleResponseDto result = mapper.toDto(subModule);

        assertThat(result).isEqualTo(new SubModuleResponseDto(7L, "Variables", 2L));
    }

    @Test
    void toSummaryDto_addsTheGivenCodelabCountAndPosition() {
        SubModule subModule = subModuleWithId(7L, "Variables", 2L);

        SubModuleSummaryResponseDto result = mapper.toSummaryDto(subModule, 4L, 2L);

        assertThat(result).isEqualTo(new SubModuleSummaryResponseDto(7L, "Variables", 4L, 2L));
    }

    @Test
    void toSummaryDto_usesThePositionArgument_notTheOneOnTheEntity() {
        SubModule subModule = subModuleWithId(7L, "Variables", 2L);

        SubModuleSummaryResponseDto result = mapper.toSummaryDto(subModule, 0L, 9L);

        assertThat(result.position()).isEqualTo(9L);
    }

    @Test
    void toDomain_buildsAnUnsavedSubModuleInTheGivenModuleAndPosition() {
        SubModule result = mapper.toDomain(new SubModuleRequestDto("Variables", 1L), BASICS, 3L);

        assertThat(result.getId()).isNull();
        assertThat(result.getName()).isEqualTo("Variables");
        assertThat(result.getModule()).isSameAs(BASICS);
        assertThat(result.getPosition()).isEqualTo(3L);
    }

    private static SubModule subModuleWithId(Long id, String name, Long position) {
        SubModule subModule = new SubModule(name, BASICS, position);
        ReflectionTestUtils.setField(subModule, "id", id);
        return subModule;
    }

    @Test
    void toDto_list_mapsEverySubModuleAndKeepsTheOrder() {
        List<SubModuleResponseDto> result = mapper.toDto(List.of(
                subModuleWithId(8L, "Loops", 2L),
                subModuleWithId(7L, "Variables", 1L)));

        assertThat(result).containsExactly(
                new SubModuleResponseDto(8L, "Loops", 2L),
                new SubModuleResponseDto(7L, "Variables", 1L));
    }

    @Test
    void toDto_emptyList_returnsAnEmptyList() {
        assertThat(mapper.toDto(List.<SubModule>of())).isEmpty();
    }

    @Test
    void toListingDto_addsTheGivenCodelabCount() {
        SubModuleListingResponseDto result = mapper.toListingDto(subModuleWithId(7L, "Variables", 1L), 5L);

        assertThat(result).isEqualTo(new SubModuleListingResponseDto(7L, "Variables", 5L));
    }
}