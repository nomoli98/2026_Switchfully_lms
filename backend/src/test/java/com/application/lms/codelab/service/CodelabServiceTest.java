package com.application.lms.codelab.service;

import com.application.lms.codelab.domain.Codelab;
import com.application.lms.codelab.dtos.CodelabRequestDto;
import com.application.lms.codelab.dtos.CodelabResponseDto;
import com.application.lms.codelab.dtos.UpdateCodelabNameRequestDto;
import com.application.lms.codelab.mapper.CodelabMapper;
import com.application.lms.codelab.repository.CodelabRepository;
import com.application.lms.exception.notFound.CodelabNotFoundException;
import com.application.lms.exception.notFound.SubModuleNotFoundException;
import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.subModule.domain.SubModule;
import com.application.lms.subModule.repository.SubModuleRepository;
import com.application.lms.exception.notFound.CodelabNotInSubModuleException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CodelabServiceTest {

    private static final Long SUB_MODULE_ID = 3L;

    @Mock
    private SubModuleRepository subModuleRepository;

    @Mock
    private CodelabRepository codelabRepository;

    private CodelabService codelabService;

    private SubModule variables;

    @BeforeEach
    void setUp() {
        // CodelabMapper has no dependencies, so the real one is used instead of a mock
        codelabService = new CodelabService(subModuleRepository, codelabRepository, new CodelabMapper());
        variables = subModuleWithId(SUB_MODULE_ID, "Variables");
    }

    // ---------- getAllCodelabBySubModule ----------

    @Test
    void getAllCodelabBySubModule_returnsEachCodelabWithItsPosition() {
        when(codelabRepository.findAllBySubModule_IdOrderByPosition(SUB_MODULE_ID)).thenReturn(List.of(
                codelabWithId(7L, "Hello world", 1L),
                codelabWithId(8L, "FizzBuzz", 2L)));

        List<CodelabResponseDto> result = codelabService.getAllCodelabBySubModule(SUB_MODULE_ID);

        assertThat(result).containsExactly(
                new CodelabResponseDto(7L, "Hello world", 1L),
                new CodelabResponseDto(8L, "FizzBuzz", 2L));
    }

    @Test
    void getAllCodelabBySubModule_keepsTheOrderOfTheRepository() {
        when(codelabRepository.findAllBySubModule_IdOrderByPosition(SUB_MODULE_ID)).thenReturn(List.of(
                codelabWithId(3L, "C", 1L),
                codelabWithId(1L, "A", 2L),
                codelabWithId(2L, "B", 3L)));

        List<CodelabResponseDto> result = codelabService.getAllCodelabBySubModule(SUB_MODULE_ID);

        assertThat(result).extracting(CodelabResponseDto::name).containsExactly("C", "A", "B");
    }

    @Test
    void getAllCodelabBySubModule_subModuleWithoutCodelabs_returnsEmptyList() {
        when(codelabRepository.findAllBySubModule_IdOrderByPosition(SUB_MODULE_ID)).thenReturn(List.of());

        List<CodelabResponseDto> result = codelabService.getAllCodelabBySubModule(SUB_MODULE_ID);

        assertThat(result).isEmpty();
        verifyNoInteractions(subModuleRepository);
    }

    // ---------- createCodelab ----------

    @Test
    void createCodelab_savesCodelabWithNameSubModuleAndNextPosition() {
        when(subModuleRepository.findById(SUB_MODULE_ID)).thenReturn(Optional.of(variables));
        when(codelabRepository.countBySubModuleId(SUB_MODULE_ID)).thenReturn(2L);
        when(codelabRepository.save(any(Codelab.class)))
                .thenAnswer(call -> savedCopyOf(call.getArgument(0), 10L));
        ArgumentCaptor<Codelab> captor = ArgumentCaptor.forClass(Codelab.class);

        codelabService.createCodelab(new CodelabRequestDto("Hello world", SUB_MODULE_ID));

        verify(codelabRepository).save(captor.capture());
        Codelab saved = captor.getValue();
        assertThat(saved.getId()).isNull();
        assertThat(saved.getName()).isEqualTo("Hello world");
        assertThat(saved.getSubModule()).isSameAs(variables);
        assertThat(saved.getPosition()).isEqualTo(3L);
    }

    @Test
    void createCodelab_firstCodelabOfASubModule_getsPositionOne() {
        when(subModuleRepository.findById(SUB_MODULE_ID)).thenReturn(Optional.of(variables));
        when(codelabRepository.countBySubModuleId(SUB_MODULE_ID)).thenReturn(0L);
        when(codelabRepository.save(any(Codelab.class)))
                .thenAnswer(call -> savedCopyOf(call.getArgument(0), 10L));

        CodelabResponseDto result = codelabService.createCodelab(new CodelabRequestDto("Hello world", SUB_MODULE_ID));

        assertThat(result.position()).isEqualTo(1L);
    }

    @Test
    void createCodelab_returnsTheSavedCodelabWithItsGeneratedId() {
        when(subModuleRepository.findById(SUB_MODULE_ID)).thenReturn(Optional.of(variables));
        when(codelabRepository.countBySubModuleId(SUB_MODULE_ID)).thenReturn(0L);
        when(codelabRepository.save(any(Codelab.class)))
                .thenAnswer(call -> savedCopyOf(call.getArgument(0), 10L));

        CodelabResponseDto result = codelabService.createCodelab(new CodelabRequestDto("Hello world", SUB_MODULE_ID));

        assertThat(result).isEqualTo(new CodelabResponseDto(10L, "Hello world", 1L));
    }

    @Test
    void createCodelab_mapsWhatTheRepositoryReturned_notTheInput() {
        when(subModuleRepository.findById(SUB_MODULE_ID)).thenReturn(Optional.of(variables));
        when(codelabRepository.countBySubModuleId(SUB_MODULE_ID)).thenReturn(0L);
        when(codelabRepository.save(any(Codelab.class))).thenReturn(codelabWithId(99L, "Stored name", 5L));

        CodelabResponseDto result = codelabService.createCodelab(new CodelabRequestDto("Hello world", SUB_MODULE_ID));

        assertThat(result).isEqualTo(new CodelabResponseDto(99L, "Stored name", 5L));
    }

    @Test
    void createCodelab_subModuleIdZero_savesCodelabWithoutSubModuleOrPosition() {
        when(codelabRepository.save(any(Codelab.class)))
                .thenAnswer(call -> savedCopyOf(call.getArgument(0), 10L));
        ArgumentCaptor<Codelab> captor = ArgumentCaptor.forClass(Codelab.class);

        CodelabResponseDto result = codelabService.createCodelab(new CodelabRequestDto("Hello world", 0L));

        verify(codelabRepository).save(captor.capture());
        assertThat(captor.getValue().getSubModule()).isNull();
        assertThat(captor.getValue().getPosition()).isNull();
        assertThat(result).isEqualTo(new CodelabResponseDto(10L, "Hello world", null));
    }

    @Test
    void createCodelab_subModuleIdZero_doesNotLookUpOrCountAnything() {
        when(codelabRepository.save(any(Codelab.class)))
                .thenAnswer(call -> savedCopyOf(call.getArgument(0), 10L));

        codelabService.createCodelab(new CodelabRequestDto("Hello world", 0L));

        verifyNoInteractions(subModuleRepository);
        verify(codelabRepository, never()).countBySubModuleId(any());
    }

    @Test
    void createCodelab_unknownSubModule_throwsSubModuleNotFoundAndSavesNothing() {
        when(subModuleRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> codelabService.createCodelab(new CodelabRequestDto("Hello world", 404L)))
                .isInstanceOf(SubModuleNotFoundException.class)
                .hasMessage("No submodule was found for id: 404");
        verify(codelabRepository, never()).save(any());
        verify(codelabRepository, never()).countBySubModuleId(any());
    }

    // ---------- getCodelabById ----------

    @Test
    void getCodelabById_existingCodelab_returnsIt() {
        when(codelabRepository.findById(7L)).thenReturn(Optional.of(codelabWithId(7L, "Hello world", 1L)));

        CodelabResponseDto result = codelabService.getCodelabById(7L);

        assertThat(result).isEqualTo(new CodelabResponseDto(7L, "Hello world", 1L));
    }

    @Test
    void getCodelabById_unknownCodelab_throwsCodelabNotFound() {
        when(codelabRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> codelabService.getCodelabById(404L))
                .isInstanceOf(CodelabNotFoundException.class)
                .hasMessage("No codelab was found for id: 404");
    }

    // ---------- updateCodelabName ----------

    @Test
    void updateCodelabName_changesTheNameOfTheLoadedCodelab() {
        Codelab codelab = codelabWithId(7L, "Hello world", 1L);
        when(codelabRepository.findById(7L)).thenReturn(Optional.of(codelab));

        codelabService.updateCodelabName(7L, new UpdateCodelabNameRequestDto("Hello Java"));

        assertThat(codelab.getName()).isEqualTo("Hello Java");
    }

    @Test
    void updateCodelabName_returnsTheUpdatedCodelab() {
        when(codelabRepository.findById(7L)).thenReturn(Optional.of(codelabWithId(7L, "Hello world", 1L)));

        CodelabResponseDto result =
                codelabService.updateCodelabName(7L, new UpdateCodelabNameRequestDto("Hello Java"));

        assertThat(result).isEqualTo(new CodelabResponseDto(7L, "Hello Java", 1L));
    }

    @Test
    void updateCodelabName_trimsTheName() {
        Codelab codelab = codelabWithId(7L, "Hello world", 1L);
        when(codelabRepository.findById(7L)).thenReturn(Optional.of(codelab));

        CodelabResponseDto result =
                codelabService.updateCodelabName(7L, new UpdateCodelabNameRequestDto("  Hello Java  "));

        assertThat(codelab.getName()).isEqualTo("Hello Java");
        assertThat(result.name()).isEqualTo("Hello Java");
    }

    @Test
    void updateCodelabName_doesNotCallSave_reliesOnDirtyChecking() {
        when(codelabRepository.findById(7L)).thenReturn(Optional.of(codelabWithId(7L, "Hello world", 1L)));

        codelabService.updateCodelabName(7L, new UpdateCodelabNameRequestDto("Hello Java"));

        verify(codelabRepository, never()).save(any());
        verifyNoInteractions(subModuleRepository);
    }

    @Test
    void updateCodelabName_unknownCodelab_throwsCodelabNotFound() {
        when(codelabRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> codelabService.updateCodelabName(404L,
                                                                  new UpdateCodelabNameRequestDto("Anything")))
                .isInstanceOf(CodelabNotFoundException.class)
                .hasMessage("No codelab was found for id: 404");
        verify(codelabRepository, never()).save(any());
    }

    // ---------- unassignCodelab ----------

    @Test
    void unassignCodelab_detachesItAndRenumbersTheOthers() {
        Codelab first = codelabWithId(1L, "First", 1L);
        Codelab second = codelabWithId(2L, "Second", 2L);
        Codelab third = codelabWithId(3L, "Third", 3L);
        when(subModuleRepository.existsById(SUB_MODULE_ID)).thenReturn(true);
        when(codelabRepository.findById(2L)).thenReturn(Optional.of(second));
        when(codelabRepository.findAllBySubModule_IdOrderByPosition(SUB_MODULE_ID)).thenReturn(List.of(first, third));

        codelabService.unassignCodelab(SUB_MODULE_ID, 2L);

        assertThat(second.getSubModule()).isNull();
        assertThat(second.getPosition()).isNull();
        assertThat(first.getPosition()).isEqualTo(1L);
        assertThat(third.getPosition()).isEqualTo(2L);
    }

    @Test
    void unassignCodelab_unknownSubModule_throwsSubModuleNotFound() {
        when(subModuleRepository.existsById(SUB_MODULE_ID)).thenReturn(false);

        assertThatThrownBy(() -> codelabService.unassignCodelab(SUB_MODULE_ID, 2L))
                .isInstanceOf(SubModuleNotFoundException.class);
        verify(codelabRepository, never()).findById(any());
    }

    @Test
    void unassignCodelab_unassignedCodelab_throwsCodelabNotInSubModule() {
        Codelab loose = new Codelab("Loose", null, null);
        ReflectionTestUtils.setField(loose, "id", 5L);
        when(subModuleRepository.existsById(SUB_MODULE_ID)).thenReturn(true);
        when(codelabRepository.findById(5L)).thenReturn(Optional.of(loose));

        assertThatThrownBy(() -> codelabService.unassignCodelab(SUB_MODULE_ID, 5L))
                .isInstanceOf(CodelabNotInSubModuleException.class)
                .hasMessage("Codelab 5 is not assigned to sub-module 3");
    }

    @Test
    void unassignCodelab_codelabOfAnotherSubModule_throwsCodelabNotInSubModuleAndKeepsIt() {
        SubModule other = subModuleWithId(99L, "Other");
        Codelab elsewhere = new Codelab("Elsewhere", other, 1L);
        ReflectionTestUtils.setField(elsewhere, "id", 6L);
        when(subModuleRepository.existsById(SUB_MODULE_ID)).thenReturn(true);
        when(codelabRepository.findById(6L)).thenReturn(Optional.of(elsewhere));

        assertThatThrownBy(() -> codelabService.unassignCodelab(SUB_MODULE_ID, 6L))
                .isInstanceOf(CodelabNotInSubModuleException.class);
        assertThat(elsewhere.getSubModule()).isSameAs(other);
    }

    // ---------- helpers ----------

    private static SubModule subModuleWithId(Long id, String name) {
        SubModule subModule = new SubModule(name, new LearningModule("Basics"), 1L);
        ReflectionTestUtils.setField(subModule, "id", id);
        return subModule;
    }

    private Codelab codelabWithId(Long id, String name, Long position) {
        Codelab codelab = new Codelab(name, variables, position);
        ReflectionTestUtils.setField(codelab, "id", id);
        return codelab;
    }

    // Returns a new object, like the database would, so the captured argument stays untouched
    private Codelab savedCopyOf(Codelab unsaved, Long id) {
        Codelab saved = new Codelab(unsaved.getName(), unsaved.getSubModule(), unsaved.getPosition());
        ReflectionTestUtils.setField(saved, "id", id);
        return saved;
    }
}