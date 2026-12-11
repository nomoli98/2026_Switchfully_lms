package com.application.lms.schoolClassCourse.service;

import com.application.lms.course.domain.Course;
import com.application.lms.course.dtos.CourseSummaryResponseDto;
import com.application.lms.course.repository.CourseRepository;
import com.application.lms.courseModule.repository.CourseModuleRepository;
import com.application.lms.exception.ConflictException;
import com.application.lms.exception.notFound.ClassNotFoundException;
import com.application.lms.exception.notFound.CourseNotFoundException;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClass.repository.SchoolClassRepository;
import com.application.lms.schoolClassCourse.domain.SchoolClassCourse;
import com.application.lms.schoolClassCourse.repository.SchoolClassCourseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SchoolClassCourseServiceTest {

    private static final Long CLASS_ID = 7L;

    @Mock
    private CourseModuleRepository courseModuleRepository;

    @Mock
    private SchoolClassCourseRepository schoolClassCourseRepository;

    @Mock
    private SchoolClassRepository schoolClassRepository;

    @Mock
    private CourseRepository courseRepository;

    private SchoolClassCourseService service;

    private SchoolClass javaClass;

    @BeforeEach
    void setUp() {
        service = new SchoolClassCourseService(courseModuleRepository, schoolClassCourseRepository,
                                               schoolClassRepository, courseRepository);
        javaClass = new SchoolClass("Java 2027", LocalDate.of(2027, 1, 4), LocalDate.of(2027, 6, 30), Set.of());
        ReflectionTestUtils.setField(javaClass, "id", CLASS_ID);
    }

    private static Course courseWithId(Long id, String name) {
        Course course = new Course(name);
        ReflectionTestUtils.setField(course, "id", id);
        return course;
    }

    // ---------- getAllCoursesByClass ----------

    @Test
    void getAllCoursesByClass_returnsEveryCourseWithItsModuleCount() {
        Course basics = courseWithId(1L, "Basics");
        Course spring = courseWithId(2L, "Spring");
        when(schoolClassCourseRepository.getAllByClassesId(CLASS_ID)).thenReturn(List.of(basics, spring));
        when(courseModuleRepository.countByCourse_Id(1L)).thenReturn(3L);
        when(courseModuleRepository.countByCourse_Id(2L)).thenReturn(0L);

        List<CourseSummaryResponseDto> result = service.getAllCoursesByClass(CLASS_ID);

        assertThat(result).containsExactly(
                new CourseSummaryResponseDto(1L, "Basics", 3L),
                new CourseSummaryResponseDto(2L, "Spring", 0L));
    }

    @Test
    void getAllCoursesByClass_returnsAnEmptyListForAClassWithoutCourses() {
        when(schoolClassCourseRepository.getAllByClassesId(CLASS_ID)).thenReturn(List.of());

        assertThat(service.getAllCoursesByClass(CLASS_ID)).isEmpty();
        verifyNoInteractions(courseModuleRepository);
    }

    // ---------- addCourseToClass ----------

    @Test
    void addCourseToClass_linksTheCourseAfterTheLastOne() {
        Course spring = courseWithId(2L, "Spring");
        when(schoolClassRepository.findById(CLASS_ID)).thenReturn(Optional.of(javaClass));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(spring));
        when(schoolClassCourseRepository.existsByClasses_IdAndCourses_Id(CLASS_ID, 2L)).thenReturn(false);
        when(schoolClassCourseRepository.findMaxPosition(CLASS_ID)).thenReturn(4L);

        service.addCourseToClass(CLASS_ID, 2L);

        ArgumentCaptor<SchoolClassCourse> saved = ArgumentCaptor.forClass(SchoolClassCourse.class);
        verify(schoolClassCourseRepository).save(saved.capture());
        assertThat(saved.getValue().getClasses()).isSameAs(javaClass);
        assertThat(saved.getValue().getCourses()).isSameAs(spring);
        assertThat(saved.getValue().getPosition()).isEqualTo(5L);
    }

    @Test
    void addCourseToClass_unknownClass_throwsClassNotFound() {
        when(schoolClassRepository.findById(CLASS_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addCourseToClass(CLASS_ID, 2L))
                .isInstanceOf(ClassNotFoundException.class);
        verify(schoolClassCourseRepository, never()).save(any());
    }

    @Test
    void addCourseToClass_unknownCourse_throwsCourseNotFound() {
        when(schoolClassRepository.findById(CLASS_ID)).thenReturn(Optional.of(javaClass));
        when(courseRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addCourseToClass(CLASS_ID, 99L))
                .isInstanceOf(CourseNotFoundException.class);
        verify(schoolClassCourseRepository, never()).save(any());
    }

    @Test
    void addCourseToClass_alreadyLinked_throwsConflict() {
        when(schoolClassRepository.findById(CLASS_ID)).thenReturn(Optional.of(javaClass));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(courseWithId(2L, "Spring")));
        when(schoolClassCourseRepository.existsByClasses_IdAndCourses_Id(CLASS_ID, 2L)).thenReturn(true);

        assertThatThrownBy(() -> service.addCourseToClass(CLASS_ID, 2L))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Course already linked to this class");
        verify(schoolClassCourseRepository, never()).save(any());
    }

    // ---------- addCoursesToClass ----------

    @Test
    void addCoursesToClass_linksEachDistinctCourseOnceInOrder() {
        Course basics = courseWithId(1L, "Basics");
        Course spring = courseWithId(2L, "Spring");
        when(schoolClassRepository.findById(CLASS_ID)).thenReturn(Optional.of(javaClass));
        when(courseRepository.findById(1L)).thenReturn(Optional.of(basics));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(spring));
        when(schoolClassCourseRepository.findMaxPosition(CLASS_ID)).thenReturn(2L);

        service.addCoursesToClass(CLASS_ID, List.of(1L, 2L, 1L));

        ArgumentCaptor<SchoolClassCourse> saved = ArgumentCaptor.forClass(SchoolClassCourse.class);
        verify(schoolClassCourseRepository, times(2)).save(saved.capture());
        assertThat(saved.getAllValues())
                .extracting(SchoolClassCourse::getCourses, SchoolClassCourse::getPosition)
                .containsExactly(tuple(basics, 3L), tuple(spring, 4L));
    }

    @Test
    void addCoursesToClass_unknownClass_throwsClassNotFound() {
        when(schoolClassRepository.findById(CLASS_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addCoursesToClass(CLASS_ID, List.of(1L)))
                .isInstanceOf(ClassNotFoundException.class);
        verifyNoInteractions(courseRepository);
    }

    @Test
    void addCoursesToClass_oneUnknownCourse_savesNothing() {
        when(schoolClassRepository.findById(CLASS_ID)).thenReturn(Optional.of(javaClass));
        when(courseRepository.findById(1L)).thenReturn(Optional.of(courseWithId(1L, "Basics")));
        when(courseRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addCoursesToClass(CLASS_ID, List.of(1L, 99L)))
                .isInstanceOf(CourseNotFoundException.class);
        verify(schoolClassCourseRepository, never()).save(any());
    }

    @Test
    void addCoursesToClass_oneAlreadyLinkedCourse_savesNothing() {
        when(schoolClassRepository.findById(CLASS_ID)).thenReturn(Optional.of(javaClass));
        when(courseRepository.findById(1L)).thenReturn(Optional.of(courseWithId(1L, "Basics")));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(courseWithId(2L, "Spring")));
        when(schoolClassCourseRepository.existsByClasses_IdAndCourses_Id(CLASS_ID, 1L)).thenReturn(false);
        when(schoolClassCourseRepository.existsByClasses_IdAndCourses_Id(CLASS_ID, 2L)).thenReturn(true);

        assertThatThrownBy(() -> service.addCoursesToClass(CLASS_ID, List.of(1L, 2L)))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Course 2 already linked to this class");
        verify(schoolClassCourseRepository, never()).save(any());
    }

    // ---------- removeCourseFromClass ----------

    @Test
    void removeCourseFromClass_deletesTheLink() {
        SchoolClassCourse link = new SchoolClassCourse(javaClass, courseWithId(2L, "Spring"), 1L);
        when(schoolClassRepository.existsById(CLASS_ID)).thenReturn(true);
        when(courseRepository.existsById(2L)).thenReturn(true);
        when(schoolClassCourseRepository.existsByClasses_IdAndCourses_Id(CLASS_ID, 2L)).thenReturn(true);
        when(schoolClassCourseRepository.findByClasses_IdAndCourses_Id(CLASS_ID, 2L)).thenReturn(link);

        service.removeCourseFromClass(CLASS_ID, 2L);

        verify(schoolClassCourseRepository).delete(link);
    }

    @Test
    void removeCourseFromClass_unknownClass_throwsClassNotFound() {
        when(schoolClassRepository.existsById(CLASS_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.removeCourseFromClass(CLASS_ID, 2L))
                .isInstanceOf(ClassNotFoundException.class);
        verify(schoolClassCourseRepository, never()).delete(any());
    }

    @Test
    void removeCourseFromClass_unknownCourse_throwsCourseNotFound() {
        when(schoolClassRepository.existsById(CLASS_ID)).thenReturn(true);
        when(courseRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.removeCourseFromClass(CLASS_ID, 99L))
                .isInstanceOf(CourseNotFoundException.class);
        verify(schoolClassCourseRepository, never()).delete(any());
    }

    @Test
    void removeCourseFromClass_courseNotLinked_throwsConflict() {
        when(schoolClassRepository.existsById(CLASS_ID)).thenReturn(true);
        when(courseRepository.existsById(2L)).thenReturn(true);
        when(schoolClassCourseRepository.existsByClasses_IdAndCourses_Id(CLASS_ID, 2L)).thenReturn(false);

        assertThatThrownBy(() -> service.removeCourseFromClass(CLASS_ID, 2L))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Course not linked to this class");
        verify(schoolClassCourseRepository, never()).delete(any());
    }

    // ---------- getCoursesNotLinkedToClass ----------

    @Test
    void getCoursesNotLinkedToClass_returnsTheOtherCoursesWithTheirModuleCount() {
        when(schoolClassRepository.existsById(CLASS_ID)).thenReturn(true);
        when(schoolClassCourseRepository.findAllNotLinkedToClass(CLASS_ID))
                .thenReturn(List.of(courseWithId(3L, "Docker")));
        when(courseModuleRepository.countByCourse_Id(3L)).thenReturn(2L);

        assertThat(service.getCoursesNotLinkedToClass(CLASS_ID))
                .containsExactly(new CourseSummaryResponseDto(3L, "Docker", 2L));
    }

    @Test
    void getCoursesNotLinkedToClass_unknownClass_throwsClassNotFound() {
        when(schoolClassRepository.existsById(CLASS_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.getCoursesNotLinkedToClass(CLASS_ID))
                .isInstanceOf(ClassNotFoundException.class);
        verify(schoolClassCourseRepository, never()).findAllNotLinkedToClass(any());
    }
}