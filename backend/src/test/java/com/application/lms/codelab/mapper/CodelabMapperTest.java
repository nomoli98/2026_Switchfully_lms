package com.application.lms.codelab.mapper;

import com.application.lms.codelab.domain.Codelab;
import com.application.lms.codelab.dtos.CodelabRequestDto;
import com.application.lms.codelab.dtos.CodelabResponseDto;
import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.subModule.domain.SubModule;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class CodelabMapperTest {

    private static final SubModule VARIABLES = subModuleWithId(3L);

    private final CodelabMapper mapper = new CodelabMapper();

    @Test
    void toDto_mapsIdNamePositionAndSubModule() {
        Codelab codelab = codelabWithId(7L, "Hello world", VARIABLES, 2L);

        CodelabResponseDto result = mapper.toDto(codelab);

        assertThat(result).isEqualTo(new CodelabResponseDto(7L, "Hello world", 2L, 3L));
    }

    @Test
    void toDto_codelabWithoutSubModule_hasNoPositionOrSubModuleId() {
        Codelab codelab = codelabWithId(7L, "Hello world", null, null);

        CodelabResponseDto result = mapper.toDto(codelab);

        assertThat(result).isEqualTo(new CodelabResponseDto(7L, "Hello world", null, null));
    }

    @Test
    void toDomain_buildsAnUnsavedCodelabInTheGivenSubModuleAndPosition() {
        Codelab result = mapper.toDomain(new CodelabRequestDto("Hello world", 3L), VARIABLES, 4L);

        assertThat(result.getId()).isNull();
        assertThat(result.getName()).isEqualTo("Hello world");
        assertThat(result.getSubModule()).isSameAs(VARIABLES);
        assertThat(result.getPosition()).isEqualTo(4L);
    }

    @Test
    void toDomain_usesTheGivenSubModule_notTheIdInTheRequest() {
        Codelab result = mapper.toDomain(new CodelabRequestDto("Hello world", 999L), null, null);

        assertThat(result.getSubModule()).isNull();
        assertThat(result.getPosition()).isNull();
    }

    private static SubModule subModuleWithId(Long id) {
        SubModule subModule = new SubModule("Variables", new LearningModule("Basics"), 1L);
        ReflectionTestUtils.setField(subModule, "id", id);
        return subModule;
    }

    private static Codelab codelabWithId(Long id, String name, SubModule subModule, Long position) {
        Codelab codelab = new Codelab(name, subModule, position);
        ReflectionTestUtils.setField(codelab, "id", id);
        return codelab;
    }

    @Test
    void toDto_list_mapsEveryCodelabAndKeepsTheOrder() {
        List<CodelabResponseDto> result = mapper.toDto(List.of(
                codelabWithId(8L, "Loops", VARIABLES, 2L),
                codelabWithId(7L, "Hello world", null, null)));

        assertThat(result).containsExactly(
                new CodelabResponseDto(8L, "Loops", 2L, 3L),
                new CodelabResponseDto(7L, "Hello world", null, null));
    }
}