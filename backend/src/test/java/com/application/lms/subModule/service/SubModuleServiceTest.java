package com.application.lms.subModule.service;

import com.application.lms.codelab.repository.CodelabRepository;
import com.application.lms.exception.notFound.LearningModuleNotFoundException;
import com.application.lms.exception.notFound.SubModuleNotFoundException;
import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.learningModule.repository.LearningModuleRepository;
import com.application.lms.subModule.domain.SubModule;
import com.application.lms.subModule.dtos.SubModuleRequestDto;
import com.application.lms.subModule.dtos.SubModuleResponseDto;
import com.application.lms.subModule.dtos.SubModuleSummaryResponseDto;
import com.application.lms.subModule.dtos.UpdateSubModuleNameRequestDto;
import com.application.lms.subModule.mapper.SubModuleMapper;
import com.application.lms.subModule.repository.SubModuleRepository;
import com.application.lms.exception.notFound.SubModuleNotInModuleException;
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
class SubModuleServiceTest {

    private static final Long MODULE_ID = 42L;

    @Mock
    private SubModuleRepository subModuleRepository;

    @Mock
    private LearningModuleRepository learningModuleRepository;

    @Mock
    private CodelabRepository codelabRepository;

    private SubModuleService subModuleService;

    private LearningModule basics;

    @BeforeEach
    void setUp() {
        // SubModuleMapper has no dependencies, so the real one is used instead of a mock
        subModuleService = new SubModuleService(subModuleRepository, learningModuleRepository,
                                                codelabRepository, new SubModuleMapper());
        basics = moduleWithId(MODULE_ID, "Basics");
    }

    // ---------- getAllSubModulesByLearningModule ----------

    @Test
    void getAllSubModulesByLearningModule_returnsEachSubModuleWithItsCodelabCountAndPosition() {
        when(subModuleRepository.findAllByModuleIdOrderByPositionAsc(MODULE_ID)).thenReturn(List.of(
                subModuleWithId(1L, "Variables", 1L),
                subModuleWithId(2L, "Loops", 2L)));
        when(codelabRepository.countBySubModuleId(1L)).thenReturn(3L);
        when(codelabRepository.countBySubModuleId(2L)).thenReturn(0L);

        List<SubModuleSummaryResponseDto> result = subModuleService.getAllSubModulesByLearningModule(MODULE_ID);

        assertThat(result).containsExactly(
                new SubModuleSummaryResponseDto(1L, "Variables", 3L, 1L),
                new SubModuleSummaryResponseDto(2L, "Loops", 0L, 2L));
    }

    @Test
    void getAllSubModulesByLearningModule_keepsTheOrderOfTheRepository() {
        when(subModuleRepository.findAllByModuleIdOrderByPositionAsc(MODULE_ID)).thenReturn(List.of(
                subModuleWithId(3L, "C", 1L),
                subModuleWithId(1L, "A", 2L),
                subModuleWithId(2L, "B", 3L)));
        when(codelabRepository.countBySubModuleId(any())).thenReturn(0L);

        List<SubModuleSummaryResponseDto> result = subModuleService.getAllSubModulesByLearningModule(MODULE_ID);

        assertThat(result).extracting(SubModuleSummaryResponseDto::name).containsExactly("C", "A", "B");
    }

    @Test
    void getAllSubModulesByLearningModule_moduleWithoutSubModules_returnsEmptyListAndCountsNothing() {
        when(subModuleRepository.findAllByModuleIdOrderByPositionAsc(MODULE_ID)).thenReturn(List.of());

        List<SubModuleSummaryResponseDto> result = subModuleService.getAllSubModulesByLearningModule(MODULE_ID);

        assertThat(result).isEmpty();
        verifyNoInteractions(codelabRepository, learningModuleRepository);
    }

    @Test
    void getAllSubModulesByLearningModule_queriesRepositoryWithTheGivenModuleId() {
        when(subModuleRepository.findAllByModuleIdOrderByPositionAsc(MODULE_ID)).thenReturn(List.of());

        subModuleService.getAllSubModulesByLearningModule(MODULE_ID);

        verify(subModuleRepository).findAllByModuleIdOrderByPositionAsc(MODULE_ID);
        verifyNoMoreInteractions(subModuleRepository);
    }

    // ---------- createSubModule ----------

    @Test
    void createSubModule_savesSubModuleWithNameModuleAndNextPosition() {
        when(learningModuleRepository.findById(MODULE_ID)).thenReturn(Optional.of(basics));
        when(subModuleRepository.countByModule_Id(MODULE_ID)).thenReturn(2L);
        when(subModuleRepository.save(any(SubModule.class)))
                .thenAnswer(call -> savedCopyOf(call.getArgument(0), 10L));
        ArgumentCaptor<SubModule> captor = ArgumentCaptor.forClass(SubModule.class);

        subModuleService.createSubModule(new SubModuleRequestDto("Variables", MODULE_ID));

        verify(subModuleRepository).save(captor.capture());
        SubModule saved = captor.getValue();
        assertThat(saved.getId()).isNull();
        assertThat(saved.getName()).isEqualTo("Variables");
        assertThat(saved.getModule()).isSameAs(basics);
        assertThat(saved.getPosition()).isEqualTo(3L);
    }

    @Test
    void createSubModule_firstSubModuleOfAModule_getsPositionOne() {
        when(learningModuleRepository.findById(MODULE_ID)).thenReturn(Optional.of(basics));
        when(subModuleRepository.countByModule_Id(MODULE_ID)).thenReturn(0L);
        when(subModuleRepository.save(any(SubModule.class)))
                .thenAnswer(call -> savedCopyOf(call.getArgument(0), 10L));

        SubModuleResponseDto result = subModuleService.createSubModule(new SubModuleRequestDto("Variables", MODULE_ID));

        assertThat(result.position()).isEqualTo(1L);
    }

    @Test
    void createSubModule_returnsTheSavedSubModuleWithItsGeneratedId() {
        when(learningModuleRepository.findById(MODULE_ID)).thenReturn(Optional.of(basics));
        when(subModuleRepository.countByModule_Id(MODULE_ID)).thenReturn(0L);
        when(subModuleRepository.save(any(SubModule.class)))
                .thenAnswer(call -> savedCopyOf(call.getArgument(0), 10L));

        SubModuleResponseDto result = subModuleService.createSubModule(new SubModuleRequestDto("Variables", MODULE_ID));

        assertThat(result).isEqualTo(new SubModuleResponseDto(10L, "Variables", 1L));
    }

    @Test
    void createSubModule_mapsWhatTheRepositoryReturned_notTheInput() {
        when(learningModuleRepository.findById(MODULE_ID)).thenReturn(Optional.of(basics));
        when(subModuleRepository.countByModule_Id(MODULE_ID)).thenReturn(0L);
        when(subModuleRepository.save(any(SubModule.class))).thenReturn(subModuleWithId(99L, "Stored name", 5L));

        SubModuleResponseDto result = subModuleService.createSubModule(new SubModuleRequestDto("Variables", MODULE_ID));

        assertThat(result).isEqualTo(new SubModuleResponseDto(99L, "Stored name", 5L));
    }

    @Test
    void createSubModule_unknownModule_throwsLearningModuleNotFoundAndSavesNothing() {
        when(learningModuleRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> subModuleService.createSubModule(new SubModuleRequestDto("Variables", 404L)))
                .isInstanceOf(LearningModuleNotFoundException.class)
                .hasMessage("No module was found for id: 404");
        verify(subModuleRepository, never()).save(any());
        verify(subModuleRepository, never()).countByModule_Id(any());
    }

    @Test
    void createSubModule_doesNotTouchCodelabs() {
        when(learningModuleRepository.findById(MODULE_ID)).thenReturn(Optional.of(basics));
        when(subModuleRepository.countByModule_Id(MODULE_ID)).thenReturn(0L);
        when(subModuleRepository.save(any(SubModule.class)))
                .thenAnswer(call -> savedCopyOf(call.getArgument(0), 10L));

        subModuleService.createSubModule(new SubModuleRequestDto("Variables", MODULE_ID));

        verifyNoInteractions(codelabRepository);
    }

    // ---------- getSubModuleById ----------

    @Test
    void getSubModuleById_existingSubModule_returnsIt() {
        when(subModuleRepository.findById(5L)).thenReturn(Optional.of(subModuleWithId(5L, "Variables", 1L)));

        SubModuleResponseDto result = subModuleService.getSubModuleById(5L);

        assertThat(result).isEqualTo(new SubModuleResponseDto(5L, "Variables", 1L));
    }

    @Test
    void getSubModuleById_unknownSubModule_throwsSubModuleNotFound() {
        when(subModuleRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> subModuleService.getSubModuleById(404L))
                .isInstanceOf(SubModuleNotFoundException.class)
                .hasMessage("No submodule was found for id: 404");
    }

    // ---------- updateSubModuleName ----------

    @Test
    void updateSubModuleName_changesTheNameOfTheLoadedSubModule() {
        SubModule subModule = subModuleWithId(5L, "Variables", 1L);
        when(subModuleRepository.findById(5L)).thenReturn(Optional.of(subModule));

        subModuleService.updateSubModuleName(5L, new UpdateSubModuleNameRequestDto("Constants"));

        assertThat(subModule.getName()).isEqualTo("Constants");
    }

    @Test
    void updateSubModuleName_returnsTheUpdatedSubModule() {
        when(subModuleRepository.findById(5L)).thenReturn(Optional.of(subModuleWithId(5L, "Variables", 1L)));

        SubModuleResponseDto result =
                subModuleService.updateSubModuleName(5L, new UpdateSubModuleNameRequestDto("Constants"));

        assertThat(result).isEqualTo(new SubModuleResponseDto(5L, "Constants", 1L));
    }

    @Test
    void updateSubModuleName_trimsTheName() {
        SubModule subModule = subModuleWithId(5L, "Variables", 1L);
        when(subModuleRepository.findById(5L)).thenReturn(Optional.of(subModule));

        SubModuleResponseDto result =
                subModuleService.updateSubModuleName(5L, new UpdateSubModuleNameRequestDto("  Constants  "));

        assertThat(subModule.getName()).isEqualTo("Constants");
        assertThat(result.name()).isEqualTo("Constants");
    }

    @Test
    void updateSubModuleName_doesNotCallSave_reliesOnDirtyChecking() {
        when(subModuleRepository.findById(5L)).thenReturn(Optional.of(subModuleWithId(5L, "Variables", 1L)));

        subModuleService.updateSubModuleName(5L, new UpdateSubModuleNameRequestDto("Constants"));

        verify(subModuleRepository, never()).save(any());
        verifyNoInteractions(learningModuleRepository, codelabRepository);
    }

    @Test
    void updateSubModuleName_unknownSubModule_throwsSubModuleNotFoundAndChangesNothing() {
        when(subModuleRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> subModuleService.updateSubModuleName(404L,
                                                                      new UpdateSubModuleNameRequestDto("Anything")))
                .isInstanceOf(SubModuleNotFoundException.class)
                .hasMessage("No submodule was found for id: 404");
        verify(subModuleRepository, never()).save(any());
    }

    // ---------- unassignSubModule ----------

    @Test
    void unassignSubModule_detachesItAndRenumbersTheOthers() {
        SubModule variables = subModuleWithId(1L, "Variables", 1L);
        SubModule loops = subModuleWithId(2L, "Loops", 2L);
        SubModule methods = subModuleWithId(3L, "Methods", 3L);
        when(learningModuleRepository.existsById(MODULE_ID)).thenReturn(true);
        when(subModuleRepository.findById(2L)).thenReturn(Optional.of(loops));
        when(subModuleRepository.findAllByModuleIdOrderByPositionAsc(MODULE_ID)).thenReturn(List.of(variables, methods));

        subModuleService.unassignSubModule(MODULE_ID, 2L);

        assertThat(loops.getModule()).isNull();
        assertThat(loops.getPosition()).isNull();
        assertThat(variables.getPosition()).isEqualTo(1L);
        assertThat(methods.getPosition()).isEqualTo(2L);
    }

    @Test
    void unassignSubModule_unknownModule_throwsLearningModuleNotFound() {
        when(learningModuleRepository.existsById(MODULE_ID)).thenReturn(false);

        assertThatThrownBy(() -> subModuleService.unassignSubModule(MODULE_ID, 2L))
                .isInstanceOf(LearningModuleNotFoundException.class);
        verify(subModuleRepository, never()).findById(any());
    }

    @Test
    void unassignSubModule_unassignedSubModule_throwsSubModuleNotInModule() {
        SubModule loose = new SubModule("Loose", null, null);
        ReflectionTestUtils.setField(loose, "id", 5L);
        when(learningModuleRepository.existsById(MODULE_ID)).thenReturn(true);
        when(subModuleRepository.findById(5L)).thenReturn(Optional.of(loose));

        assertThatThrownBy(() -> subModuleService.unassignSubModule(MODULE_ID, 5L))
                .isInstanceOf(SubModuleNotInModuleException.class)
                .hasMessage("Sub-module 5 is not assigned to module 42");
    }

    @Test
    void unassignSubModule_subModuleOfAnotherModule_throwsSubModuleNotInModuleAndKeepsIt() {
        LearningModule other = moduleWithId(99L, "Other");
        SubModule elsewhere = new SubModule("Elsewhere", other, 1L);
        ReflectionTestUtils.setField(elsewhere, "id", 6L);
        when(learningModuleRepository.existsById(MODULE_ID)).thenReturn(true);
        when(subModuleRepository.findById(6L)).thenReturn(Optional.of(elsewhere));

        assertThatThrownBy(() -> subModuleService.unassignSubModule(MODULE_ID, 6L))
                .isInstanceOf(SubModuleNotInModuleException.class);
        assertThat(elsewhere.getModule()).isSameAs(other);
    }

    // ---------- helpers ----------

    private static LearningModule moduleWithId(Long id, String name) {
        LearningModule module = new LearningModule(name);
        ReflectionTestUtils.setField(module, "id", id);
        return module;
    }

    private SubModule subModuleWithId(Long id, String name, Long position) {
        SubModule subModule = new SubModule(name, basics, position);
        ReflectionTestUtils.setField(subModule, "id", id);
        return subModule;
    }

    // Returns a new object, like the database would, so the captured argument stays untouched
    private SubModule savedCopyOf(SubModule unsaved, Long id) {
        SubModule saved = new SubModule(unsaved.getName(), unsaved.getModule(), unsaved.getPosition());
        ReflectionTestUtils.setField(saved, "id", id);
        return saved;
    }
}