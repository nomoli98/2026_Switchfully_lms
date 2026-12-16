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
                new CodelabResponseDto(7L, "Hello world", 1L, SUB_MODULE_ID),
                new CodelabResponseDto(8L, "FizzBuzz", 2L, SUB_MODULE_ID));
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

        assertThat(result).isEqualTo(new CodelabResponseDto(10L, "Hello world", 1L, SUB_MODULE_ID));
    }

    @Test
    void createCodelab_mapsWhatTheRepositoryReturned_notTheInput() {
        when(subModuleRepository.findById(SUB_MODULE_ID)).thenReturn(Optional.of(variables));
        when(codelabRepository.countBySubModuleId(SUB_MODULE_ID)).thenReturn(0L);
        when(codelabRepository.save(any(Codelab.class))).thenReturn(codelabWithId(99L, "Stored name", 5L));

        CodelabResponseDto result = codelabService.createCodelab(new CodelabRequestDto("Hello world", SUB_MODULE_ID));

        assertThat(result).isEqualTo(new CodelabResponseDto(99L, "Stored name", 5L, SUB_MODULE_ID));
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
        assertThat(result).isEqualTo(new CodelabResponseDto(10L, "Hello world", null, null));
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

        assertThat(result).isEqualTo(new CodelabResponseDto(7L, "Hello world", 1L, SUB_MODULE_ID));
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

        assertThat(result).isEqualTo(new CodelabResponseDto(7L, "Hello Java", 1L, SUB_MODULE_ID));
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

    // ---------- getAllCodelabBySchoolClass ----------

    @Test
    void getAllCodelabBySchoolClass_returnsTheEntitiesOfTheRepositoryInTheirOrder() {
        Codelab helloWorld = codelabWithId(7L, "Hello world", 1L);
        Codelab fizzBuzz = codelabWithId(8L, "FizzBuzz", 2L);
        when(codelabRepository.findAllBySchoolClassId(10L)).thenReturn(List.of(helloWorld, fizzBuzz));

        List<Codelab> result = codelabService.getAllCodelabBySchoolClass(10L);

        assertThat(result).containsExactly(helloWorld, fizzBuzz);
    }

    @Test
    void getAllCodelabBySchoolClass_moduleSharedByTwoCourses_returnsEachCodelabOnce() {
        Codelab helloWorld = codelabWithId(7L, "Hello world", 1L);
        Codelab fizzBuzz = codelabWithId(8L, "FizzBuzz", 2L);
        // the query returns a codelab once per course its module is in
        when(codelabRepository.findAllBySchoolClassId(10L))
                .thenReturn(List.of(helloWorld, fizzBuzz, helloWorld, fizzBuzz));

        List<Codelab> result = codelabService.getAllCodelabBySchoolClass(10L);

        assertThat(result).containsExactly(helloWorld, fizzBuzz);
    }

    @Test
    void getAllCodelabBySchoolClass_classWithoutCodelabs_returnsEmptyList() {
        when(codelabRepository.findAllBySchoolClassId(10L)).thenReturn(List.of());

        assertThat(codelabService.getAllCodelabBySchoolClass(10L)).isEmpty();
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