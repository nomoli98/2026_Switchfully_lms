package com.application.lms.course.service;

import com.application.lms.course.domain.Course;
import com.application.lms.course.dtos.CourseRequestDto;
import com.application.lms.course.dtos.CourseResponseDto;
import com.application.lms.course.dtos.UpdateCourseNameRequestDto;
import com.application.lms.course.mapper.CourseMapper;
import com.application.lms.course.repository.CourseRepository;
import com.application.lms.courseModule.repository.CourseModuleRepository;
import com.application.lms.exception.notFound.ClassNotFoundException;
import com.application.lms.exception.notFound.CourseNotFoundException;
import com.application.lms.schoolClassCourse.service.SchoolClassCourseService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CourseServiceTest {

    @Mock
    private CourseModuleRepository courseModuleRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private SchoolClassCourseService schoolClassCourseService;

    private CourseService courseService;

    @BeforeEach
    void setUp() {
        // CourseMapper has no dependencies, so the real one is used instead of a mock
        courseService = new CourseService(courseRepository,
                                          courseModuleRepository,
                                          new CourseMapper(),
                                          schoolClassCourseService);
    }

    // ---------- createCourse ----------

    @Test
    void createCourse_savesCourseWithRequestedName() {
        when(courseRepository.save(any(Course.class))).thenAnswer(call -> savedCopyOf(call.getArgument(0), 10L));
        ArgumentCaptor<Course> captor = ArgumentCaptor.forClass(Course.class);

        courseService.createCourse(new CourseRequestDto("Spring Boot", null));

        verify(courseRepository).save(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("Spring Boot");
        assertThat(captor.getValue().getId()).isNull();
    }

    @Test
    void createCourse_returnsTheSavedCourseWithItsGeneratedId() {
        when(courseRepository.save(any(Course.class))).thenAnswer(call -> savedCopyOf(call.getArgument(0), 10L));

        CourseResponseDto result = courseService.createCourse(new CourseRequestDto("Spring Boot", null));

        assertThat(result).isEqualTo(new CourseResponseDto(10L, "Spring Boot"));
    }

    @Test
    void createCourse_mapsWhatTheRepositoryReturned_notTheInput() {
        Course stored = courseWithId(99L, "Stored name");
        when(courseRepository.save(any(Course.class))).thenReturn(stored);

        CourseResponseDto result = courseService.createCourse(new CourseRequestDto("Spring Boot", null));

        assertThat(result).isEqualTo(new CourseResponseDto(99L, "Stored name"));
    }

    @Test
    void createCourse_withoutClassId_doesNotLinkToAClass() {
        when(courseRepository.save(any(Course.class))).thenAnswer(call -> savedCopyOf(call.getArgument(0), 10L));

        courseService.createCourse(new CourseRequestDto("Spring Boot", null));

        verifyNoInteractions(schoolClassCourseService);
    }

    @Test
    void createCourse_withClassId_linksTheSavedCourseToThatClass() {
        when(courseRepository.save(any(Course.class))).thenAnswer(call -> savedCopyOf(call.getArgument(0), 10L));

        CourseResponseDto result = courseService.createCourse(new CourseRequestDto("Spring Boot", 3L));

        verify(schoolClassCourseService).addCourseToClass(3L, 10L);
        assertThat(result).isEqualTo(new CourseResponseDto(10L, "Spring Boot"));
    }

    @Test
    void createCourse_withUnknownClassId_propagatesClassNotFound() {
        when(courseRepository.save(any(Course.class))).thenAnswer(call -> savedCopyOf(call.getArgument(0), 10L));
        doThrow(new ClassNotFoundException(404L)).when(schoolClassCourseService).addCourseToClass(404L, 10L);

        assertThatThrownBy(() -> courseService.createCourse(new CourseRequestDto("Spring Boot", 404L)))
                .isInstanceOf(ClassNotFoundException.class);
    }

    // ---------- getCourseById ----------

    @Test
    void getCourseById_existingCourse_returnsIt() {
        when(courseRepository.findById(5L)).thenReturn(Optional.of(courseWithId(5L, "Java")));

        CourseResponseDto result = courseService.getCourseById(5L);

        assertThat(result).isEqualTo(new CourseResponseDto(5L, "Java"));
    }

    @Test
    void getCourseById_unknownCourse_throwsCourseNotFound() {
        when(courseRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> courseService.getCourseById(404L))
                .isInstanceOf(CourseNotFoundException.class)
                .hasMessageContaining("404");
    }

    // ---------- updateCourse ----------

    @Test
    void updateCourse_changesTheNameOfTheLoadedCourse() {
        Course course = courseWithId(5L, "Java");
        when(courseRepository.findById(5L)).thenReturn(Optional.of(course));

        courseService.updateCourse(5L, new UpdateCourseNameRequestDto("Java Advanced"));

        assertThat(course.getName()).isEqualTo("Java Advanced");
    }

    @Test
    void updateCourse_returnsTheUpdatedCourse() {
        when(courseRepository.findById(5L)).thenReturn(Optional.of(courseWithId(5L, "Java")));

        CourseResponseDto result = courseService.updateCourse(5L, new UpdateCourseNameRequestDto("Java Advanced"));

        assertThat(result).isEqualTo(new CourseResponseDto(5L, "Java Advanced"));
    }

    @Test
    void updateCourse_trimsTheName() {
        Course course = courseWithId(5L, "Java");
        when(courseRepository.findById(5L)).thenReturn(Optional.of(course));

        CourseResponseDto result = courseService.updateCourse(5L, new UpdateCourseNameRequestDto("  Java Advanced  "));

        assertThat(course.getName()).isEqualTo("Java Advanced");
        assertThat(result.name()).isEqualTo("Java Advanced");
    }

    @Test
    void updateCourse_doesNotCallSave_reliesOnDirtyChecking() {
        when(courseRepository.findById(5L)).thenReturn(Optional.of(courseWithId(5L, "Java")));

        courseService.updateCourse(5L, new UpdateCourseNameRequestDto("Java Advanced"));

        verify(courseRepository, never()).save(any());
    }

    @Test
    void updateCourse_unknownCourse_throwsCourseNotFoundAndChangesNothing() {
        when(courseRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> courseService.updateCourse(404L, new UpdateCourseNameRequestDto("Anything")))
                .isInstanceOf(CourseNotFoundException.class);
        verify(courseRepository, never()).save(any());
    }

    // ---------- helpers ----------

    private static Course courseWithId(Long id, String name) {
        return withId(new Course(name), id);
    }

    // Returns a new object, like the database would, so the captured argument stays untouched
    private static Course savedCopyOf(Course unsaved, Long id) {
        return courseWithId(id, unsaved.getName());
    }

    private static Course withId(Course course, Long id) {
        ReflectionTestUtils.setField(course, "id", id);
        return course;
    }
}
