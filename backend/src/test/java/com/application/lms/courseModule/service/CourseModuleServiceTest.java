package com.application.lms.courseModule.service;

import com.application.lms.course.domain.Course;
import com.application.lms.course.repository.CourseRepository;
import com.application.lms.courseModule.domain.CourseModule;
import com.application.lms.courseModule.dtos.AssignModulesRequestDto;
import com.application.lms.courseModule.repository.CourseModuleRepository;
import com.application.lms.exception.ConflictException;
import com.application.lms.exception.notFound.CourseModuleNotFoundException;
import com.application.lms.exception.notFound.CourseNotFoundException;
import com.application.lms.exception.notFound.LearningModuleNotFoundException;
import com.application.lms.learningModule.domain.LearningModule;
import com.application.lms.learningModule.dtos.LearningModuleSummaryResponseDto;
import com.application.lms.learningModule.repository.LearningModuleRepository;
import com.application.lms.learningModule.service.LearningModuleService;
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
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CourseModuleServiceTest {

    private static final Long COURSE_ID = 42L;

    @Mock
    private CourseModuleRepository courseModuleRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private LearningModuleRepository learningModuleRepository;

    @Mock
    private LearningModuleService learningModuleService;

    private CourseModuleService courseModuleService;

    private Course java;

    @BeforeEach
    void setUp() {
        courseModuleService = new CourseModuleService(courseModuleRepository, courseRepository,
                learningModuleRepository, learningModuleService);
        java = new Course("Java");
        ReflectionTestUtils.setField(java, "id", COURSE_ID);
    }

    // ---------- assignModules ----------

    @Test
    void assignModules_addsTheModulesAfterTheExistingOnes() {
        LearningModule basics = moduleWithId(1L, "Basics");
        LearningModule oop = moduleWithId(2L, "OOP");
        when(courseRepository.findById(COURSE_ID)).thenReturn(Optional.of(java));
        when(learningModuleRepository.findById(1L)).thenReturn(Optional.of(basics));
        when(learningModuleRepository.findById(2L)).thenReturn(Optional.of(oop));
        when(courseModuleRepository.countByCourse_Id(COURSE_ID)).thenReturn(2L);

        courseModuleService.assignModules(COURSE_ID, new AssignModulesRequestDto(List.of(1L, 2L)));

        ArgumentCaptor<CourseModule> saved = ArgumentCaptor.forClass(CourseModule.class);
        verify(courseModuleRepository, times(2)).save(saved.capture());
        assertThat(saved.getAllValues())
                .extracting(CourseModule::getLearningModule, CourseModule::getPosition)
                .containsExactly(
                        tuple(basics, 3L),
                        tuple(oop, 4L));
        assertThat(saved.getAllValues()).allSatisfy(link -> assertThat(link.getCourse()).isSameAs(java));
    }

    @Test
    void assignModules_returnsTheUpdatedListOfTheCourse() {
        List<LearningModuleSummaryResponseDto> updatedList =
                List.of(new LearningModuleSummaryResponseDto(1L, "Basics", 0L, 1L));
        when(courseRepository.findById(COURSE_ID)).thenReturn(Optional.of(java));
        when(learningModuleRepository.findById(1L)).thenReturn(Optional.of(moduleWithId(1L, "Basics")));
        when(courseModuleRepository.countByCourse_Id(COURSE_ID)).thenReturn(0L);
        when(learningModuleService.getAllLearningModulesByCourse(COURSE_ID)).thenReturn(updatedList);

        List<LearningModuleSummaryResponseDto> result =
                courseModuleService.assignModules(COURSE_ID, new AssignModulesRequestDto(List.of(1L)));

        assertThat(result).isEqualTo(updatedList);
    }

    @Test
    void assignModules_sameIdTwiceInTheRequest_isAssignedOnce() {
        when(courseRepository.findById(COURSE_ID)).thenReturn(Optional.of(java));
        when(learningModuleRepository.findById(1L)).thenReturn(Optional.of(moduleWithId(1L, "Basics")));
        when(courseModuleRepository.countByCourse_Id(COURSE_ID)).thenReturn(0L);

        courseModuleService.assignModules(COURSE_ID, new AssignModulesRequestDto(List.of(1L, 1L)));

        verify(courseModuleRepository, times(1)).save(any(CourseModule.class));
    }

    @Test
    void assignModules_unknownCourse_throwsAndSavesNothing() {
        when(courseRepository.findById(COURSE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> courseModuleService.assignModules(COURSE_ID, new AssignModulesRequestDto(List.of(1L))))
                .isInstanceOf(CourseNotFoundException.class);
        verify(courseModuleRepository, never()).save(any());
    }

    @Test
    void assignModules_unknownModule_throwsAndSavesNothing() {
        when(courseRepository.findById(COURSE_ID)).thenReturn(Optional.of(java));
        when(learningModuleRepository.findById(1L)).thenReturn(Optional.of(moduleWithId(1L, "Basics")));
        when(learningModuleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> courseModuleService.assignModules(COURSE_ID, new AssignModulesRequestDto(List.of(1L, 99L))))
                .isInstanceOf(LearningModuleNotFoundException.class);
        verify(courseModuleRepository, never()).save(any());
    }

    @Test
    void assignModules_moduleAlreadyInTheCourse_throwsConflictAndSavesNothing() {
        when(courseRepository.findById(COURSE_ID)).thenReturn(Optional.of(java));
        when(learningModuleRepository.findById(1L)).thenReturn(Optional.of(moduleWithId(1L, "Basics")));
        when(courseModuleRepository.existsByCourse_IdAndLearningModule_Id(COURSE_ID, 1L)).thenReturn(true);

        assertThatThrownBy(() -> courseModuleService.assignModules(COURSE_ID, new AssignModulesRequestDto(List.of(1L))))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Module 1 is already assigned to course 42");
        verify(courseModuleRepository, never()).save(any());
    }

    // ---------- removeModule ----------

    @Test
    void removeModule_deletesTheLinkAndRenumbersTheOthers() {
        LearningModule basics = moduleWithId(1L, "Basics");
        LearningModule oop = moduleWithId(2L, "OOP");
        LearningModule streams = moduleWithId(3L, "Streams");
        CourseModule removed = new CourseModule(java, oop, 2L);
        CourseModule first = new CourseModule(java, basics, 1L);
        CourseModule last = new CourseModule(java, streams, 3L);
        when(courseRepository.existsById(COURSE_ID)).thenReturn(true);
        when(courseModuleRepository.findByCourse_IdAndLearningModule_Id(COURSE_ID, 2L)).thenReturn(Optional.of(removed));
        when(courseModuleRepository.findAllByCourse_IdOrderByPositionAsc(COURSE_ID)).thenReturn(List.of(first, last));

        courseModuleService.removeModule(COURSE_ID, 2L);

        verify(courseModuleRepository).delete(removed);
        assertThat(first.getPosition()).isEqualTo(1L);
        assertThat(last.getPosition()).isEqualTo(2L);
    }

    @Test
    void removeModule_unknownCourse_throwsAndDeletesNothing() {
        when(courseRepository.existsById(COURSE_ID)).thenReturn(false);

        assertThatThrownBy(() -> courseModuleService.removeModule(COURSE_ID, 1L))
                .isInstanceOf(CourseNotFoundException.class);
        verify(courseModuleRepository, never()).delete(any());
    }

    @Test
    void removeModule_moduleNotInTheCourse_throwsAndDeletesNothing() {
        when(courseRepository.existsById(COURSE_ID)).thenReturn(true);
        when(courseModuleRepository.findByCourse_IdAndLearningModule_Id(COURSE_ID, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> courseModuleService.removeModule(COURSE_ID, 1L))
                .isInstanceOf(CourseModuleNotFoundException.class)
                .hasMessage("Module 1 is not assigned to course 42");
        verify(courseModuleRepository, never()).delete(any());
    }

    // ---------- helpers ----------

    private static LearningModule moduleWithId(Long id, String name) {
        LearningModule module = new LearningModule(name);
        ReflectionTestUtils.setField(module, "id", id);
        return module;
    }
}