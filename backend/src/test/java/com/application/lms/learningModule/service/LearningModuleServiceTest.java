package com.application.lms.learningModule.service;

import com.application.lms.course.domain.Course;
import com.application.lms.courseModule.domain.CourseModule;
import com.application.lms.courseModule.repository.CourseModuleRepository;
import com.application.lms.exception.notFound.LearningModuleNotFoundException;
import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.learningModule.dtos.LearningModuleRequestDto;
import com.application.lms.learningModule.dtos.LearningModuleResponseDto;
import com.application.lms.learningModule.dtos.LearningModuleSummaryResponseDto;
import com.application.lms.learningModule.dtos.UpdateLearningModuleNameRequestDto;
import com.application.lms.learningModule.mapper.LearningModuleMapper;
import com.application.lms.learningModule.repository.LearningModuleRepository;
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
class LearningModuleServiceTest {

    private static final Long COURSE_ID = 42L;
    private static final Course COURSE = new Course("Java");

    @Mock
    private LearningModuleRepository learningModuleRepository;

    @Mock
    private CourseModuleRepository courseModuleRepository;

    @Mock
    private SubModuleRepository subModuleRepository;

    private LearningModuleService learningModuleService;

    @BeforeEach
    void setUp() {
        // LearningModuleMapper has no dependencies, so the real one is used instead of a mock
        learningModuleService = new LearningModuleService(learningModuleRepository, courseModuleRepository,
                                                          subModuleRepository, new LearningModuleMapper());
    }

    // ---------- getAllLearningModulesByCourse ----------

    @Test
    void getAllLearningModulesByCourse_returnsEachModuleWithItsSubModuleCountAndPosition() {
        LearningModule basics = moduleWithId(1L, "Basics");
        LearningModule oop = moduleWithId(2L, "OOP");
        when(courseModuleRepository.findAllByCourse_IdOrderByPositionAsc(COURSE_ID)).thenReturn(List.of(
                new CourseModule(COURSE, basics, 1L),
                new CourseModule(COURSE, oop, 2L)));
        when(subModuleRepository.countByModule_Id(1L)).thenReturn(3L);
        when(subModuleRepository.countByModule_Id(2L)).thenReturn(5L);

        List<LearningModuleSummaryResponseDto> result = learningModuleService.getAllLearningModulesByCourse(COURSE_ID);

        assertThat(result).containsExactly(
                new LearningModuleSummaryResponseDto(1L, "Basics", 3L, 1L),
                new LearningModuleSummaryResponseDto(2L, "OOP", 5L, 2L));
    }

    @Test
    void getAllLearningModulesByCourse_moduleWithoutSubModules_hasSubModuleCountZero() {
        when(courseModuleRepository.findAllByCourse_IdOrderByPositionAsc(COURSE_ID))
                .thenReturn(List.of(new CourseModule(COURSE, moduleWithId(1L, "Basics"), 1L)));
        when(subModuleRepository.countByModule_Id(1L)).thenReturn(0L);

        List<LearningModuleSummaryResponseDto> result = learningModuleService.getAllLearningModulesByCourse(COURSE_ID);

        assertThat(result).singleElement()
                          .extracting(LearningModuleSummaryResponseDto::subModuleCount)
                          .isEqualTo(0L);
    }

    @Test
    void getAllLearningModulesByCourse_courseWithoutModules_returnsEmptyListAndCountsNothing() {
        when(courseModuleRepository.findAllByCourse_IdOrderByPositionAsc(COURSE_ID)).thenReturn(List.of());

        List<LearningModuleSummaryResponseDto> result = learningModuleService.getAllLearningModulesByCourse(COURSE_ID);

        assertThat(result).isEmpty();
        verifyNoInteractions(subModuleRepository, learningModuleRepository);
    }

    @Test
    void getAllLearningModulesByCourse_queriesRepositoryWithTheGivenCourseId() {
        when(courseModuleRepository.findAllByCourse_IdOrderByPositionAsc(COURSE_ID)).thenReturn(List.of());

        learningModuleService.getAllLearningModulesByCourse(COURSE_ID);

        verify(courseModuleRepository).findAllByCourse_IdOrderByPositionAsc(COURSE_ID);
        verifyNoMoreInteractions(courseModuleRepository);
    }

    @Test
    void getAllLearningModulesByCourse_keepsTheOrderOfTheRepository() {
        when(courseModuleRepository.findAllByCourse_IdOrderByPositionAsc(COURSE_ID)).thenReturn(List.of(
                new CourseModule(COURSE, moduleWithId(3L, "C"), 3L),
                new CourseModule(COURSE, moduleWithId(1L, "A"), 1L),
                new CourseModule(COURSE, moduleWithId(2L, "B"), 2L)));
        when(subModuleRepository.countByModule_Id(any())).thenReturn(1L);

        List<LearningModuleSummaryResponseDto> result = learningModuleService.getAllLearningModulesByCourse(COURSE_ID);

        assertThat(result).extracting(LearningModuleSummaryResponseDto::name).containsExactly("C", "A", "B");
    }

    @Test
    void getAllLearningModulesByCourse_usesThePositionOfTheCourseModuleLink() {
        when(courseModuleRepository.findAllByCourse_IdOrderByPositionAsc(COURSE_ID))
                .thenReturn(List.of(new CourseModule(COURSE, moduleWithId(1L, "Basics"), 7L)));
        when(subModuleRepository.countByModule_Id(1L)).thenReturn(0L);

        List<LearningModuleSummaryResponseDto> result = learningModuleService.getAllLearningModulesByCourse(COURSE_ID);

        assertThat(result).singleElement()
                          .extracting(LearningModuleSummaryResponseDto::position)
                          .isEqualTo(7L);
    }

    // ---------- getAllLearningModules ----------

    @Test
    void getAllLearningModules_returnsEveryModuleInTheOrderOfTheRepository() {
        when(learningModuleRepository.findAllByOrderByNameAsc()).thenReturn(List.of(
                moduleWithId(2L, "Basics"),
                moduleWithId(1L, "OOP")));

        List<LearningModuleResponseDto> result = learningModuleService.getAllLearningModules();

        assertThat(result).containsExactly(
                new LearningModuleResponseDto(2L, "Basics"),
                new LearningModuleResponseDto(1L, "OOP"));
    }

    @Test
    void getAllLearningModules_withoutModules_returnsAnEmptyList() {
        when(learningModuleRepository.findAllByOrderByNameAsc()).thenReturn(List.of());

        assertThat(learningModuleService.getAllLearningModules()).isEmpty();
    }

    @Test
    void getAllLearningModules_doesNotTouchCourseModulesOrSubModules() {
        when(learningModuleRepository.findAllByOrderByNameAsc()).thenReturn(List.of(moduleWithId(1L, "Basics")));

        learningModuleService.getAllLearningModules();

        verifyNoInteractions(courseModuleRepository, subModuleRepository);
    }

    // ---------- createLearningModule ----------

    @Test
    void createLearningModule_savesModuleWithRequestedName() {
        when(learningModuleRepository.save(any(LearningModule.class)))
                .thenAnswer(call -> savedCopyOf(call.getArgument(0), 10L));
        ArgumentCaptor<LearningModule> captor = ArgumentCaptor.forClass(LearningModule.class);

        learningModuleService.createLearningModule(new LearningModuleRequestDto("Basics"));

        verify(learningModuleRepository).save(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("Basics");
        assertThat(captor.getValue().getId()).isNull();
    }

    @Test
    void createLearningModule_returnsTheSavedModuleWithItsGeneratedId() {
        when(learningModuleRepository.save(any(LearningModule.class)))
                .thenAnswer(call -> savedCopyOf(call.getArgument(0), 10L));

        LearningModuleResponseDto result = learningModuleService.createLearningModule(new LearningModuleRequestDto("Basics"));

        assertThat(result).isEqualTo(new LearningModuleResponseDto(10L, "Basics"));
    }

    @Test
    void createLearningModule_mapsWhatTheRepositoryReturned_notTheInput() {
        when(learningModuleRepository.save(any(LearningModule.class))).thenReturn(moduleWithId(99L, "Stored name"));

        LearningModuleResponseDto result = learningModuleService.createLearningModule(new LearningModuleRequestDto("Basics"));

        assertThat(result).isEqualTo(new LearningModuleResponseDto(99L, "Stored name"));
    }

    @Test
    void createLearningModule_doesNotTouchCourseModulesOrSubModules() {
        when(learningModuleRepository.save(any(LearningModule.class)))
                .thenAnswer(call -> savedCopyOf(call.getArgument(0), 10L));

        learningModuleService.createLearningModule(new LearningModuleRequestDto("Basics"));

        verifyNoInteractions(courseModuleRepository, subModuleRepository);
    }

    // ---------- getLearningModuleById ----------

    @Test
    void getLearningModuleById_existingModule_returnsIt() {
        when(learningModuleRepository.findById(5L)).thenReturn(Optional.of(moduleWithId(5L, "Basics")));

        LearningModuleResponseDto result = learningModuleService.getLearningModuleById(5L);

        assertThat(result).isEqualTo(new LearningModuleResponseDto(5L, "Basics"));
    }

    @Test
    void getLearningModuleById_unknownModule_throwsLearningModuleNotFound() {
        when(learningModuleRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> learningModuleService.getLearningModuleById(404L))
                .isInstanceOf(LearningModuleNotFoundException.class)
                .hasMessage("No module was found for id: 404");
    }

    // ---------- updateLearningModule ----------

    @Test
    void updateLearningModule_changesTheNameOfTheLoadedModule() {
        LearningModule module = moduleWithId(5L, "Basics");
        when(learningModuleRepository.findById(5L)).thenReturn(Optional.of(module));

        learningModuleService.updateLearningModule(5L, new UpdateLearningModuleNameRequestDto("Advanced"));

        assertThat(module.getName()).isEqualTo("Advanced");
    }

    @Test
    void updateLearningModule_returnsTheUpdatedModule() {
        when(learningModuleRepository.findById(5L)).thenReturn(Optional.of(moduleWithId(5L, "Basics")));

        LearningModuleResponseDto result =
                learningModuleService.updateLearningModule(5L, new UpdateLearningModuleNameRequestDto("Advanced"));

        assertThat(result).isEqualTo(new LearningModuleResponseDto(5L, "Advanced"));
    }

    @Test
    void updateLearningModule_trimsTheName() {
        LearningModule module = moduleWithId(5L, "Basics");
        when(learningModuleRepository.findById(5L)).thenReturn(Optional.of(module));

        LearningModuleResponseDto result =
                learningModuleService.updateLearningModule(5L, new UpdateLearningModuleNameRequestDto("  Advanced  "));

        assertThat(module.getName()).isEqualTo("Advanced");
        assertThat(result.name()).isEqualTo("Advanced");
    }

    @Test
    void updateLearningModule_doesNotCallSave_reliesOnDirtyChecking() {
        when(learningModuleRepository.findById(5L)).thenReturn(Optional.of(moduleWithId(5L, "Basics")));

        learningModuleService.updateLearningModule(5L, new UpdateLearningModuleNameRequestDto("Advanced"));

        verify(learningModuleRepository, never()).save(any());
        verifyNoInteractions(courseModuleRepository, subModuleRepository);
    }

    @Test
    void updateLearningModule_unknownModule_throwsLearningModuleNotFoundAndChangesNothing() {
        when(learningModuleRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> learningModuleService.updateLearningModule(404L,
                                                                            new UpdateLearningModuleNameRequestDto("Anything")))
                .isInstanceOf(LearningModuleNotFoundException.class);
        verify(learningModuleRepository, never()).save(any());
    }

    // ---------- helpers ----------

    private static LearningModule moduleWithId(Long id, String name) {
        LearningModule module = new LearningModule(name);
        ReflectionTestUtils.setField(module, "id", id);
        return module;
    }

    // Returns a new object, like the database would, so the captured argument stays untouched
    private static LearningModule savedCopyOf(LearningModule unsaved, Long id) {
        return moduleWithId(id, unsaved.getName());
    }
}