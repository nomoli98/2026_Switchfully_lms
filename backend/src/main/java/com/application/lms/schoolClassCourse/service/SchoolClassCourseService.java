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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.List;

@Transactional
@Service
@Validated
public class SchoolClassCourseService {
    private final CourseModuleRepository courseModuleRepository;
    private final SchoolClassCourseRepository schoolClassCourseRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final CourseRepository courseRepository;

    public SchoolClassCourseService(CourseModuleRepository courseModuleRepository,
                                    SchoolClassCourseRepository schoolClassCourseRepository,
                                    SchoolClassRepository schoolClassRepository,
                                    CourseRepository courseRepository) {
        this.courseModuleRepository = courseModuleRepository;
        this.schoolClassCourseRepository = schoolClassCourseRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.courseRepository = courseRepository;
    }


    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyAuthority('coach', 'student')")
    public List<CourseSummaryResponseDto> getAllCoursesByClass(Long classId) {
        List<Course> courses = schoolClassCourseRepository.getAllByClassesId(classId);
        List<CourseSummaryResponseDto> responseCourses = new ArrayList<>();
        for (Course course : courses) {
            Long moduleCount = courseModuleRepository.countByCourse_Id(course.getId());
            responseCourses.add(new CourseSummaryResponseDto(
                    course.getId(),
                    course.getName(),
                    moduleCount
            ));
        }
        return responseCourses;
    }

    @PreAuthorize("hasAuthority('coach')")
    public void addCourseToClass(Long classId, Long courseId) {
        SchoolClass schoolClass = schoolClassRepository.findById(classId)
                                                       .orElseThrow(() -> new ClassNotFoundException(
                                                               classId));
        Course course = courseRepository.findById(courseId)
                                        .orElseThrow(() -> new CourseNotFoundException(courseId));

        if (schoolClassCourseRepository.existsByClasses_IdAndCourses_Id(classId, courseId)) {
            throw new ConflictException("Course already linked to this class");
        }

        Long nextPosition = schoolClassCourseRepository.findMaxPosition(classId) + 1;
        schoolClassCourseRepository.save(new SchoolClassCourse(schoolClass, course, nextPosition));
    }

    @PreAuthorize("hasAuthority('coach')")
    public void addCoursesToClass(Long classId, List<Long> courseIds) {
        SchoolClass schoolClass = schoolClassRepository.findById(classId)
                                                       .orElseThrow(() -> new ClassNotFoundException(
                                                               classId));

        List<Course> coursesToLink = new ArrayList<>();
        for (Long courseId : courseIds.stream().distinct().toList()) {
            Course course = courseRepository.findById(courseId)
                                            .orElseThrow(() -> new CourseNotFoundException(courseId));
            if (schoolClassCourseRepository.existsByClasses_IdAndCourses_Id(classId, courseId)) {
                throw new ConflictException("Course " + courseId + " already linked to this class");
            }
            coursesToLink.add(course);
        }

        long position = schoolClassCourseRepository.findMaxPosition(classId);
        for (Course course : coursesToLink) {
            schoolClassCourseRepository.save(new SchoolClassCourse(schoolClass, course, ++position));
        }
    }

    @PreAuthorize("hasAuthority('coach')")
    public void removeCourseFromClass(Long classId, Long courseId) {
        if (!schoolClassRepository.existsById(classId)) throw new ClassNotFoundException(classId);
        if (!courseRepository.existsById(courseId)) throw new CourseNotFoundException(courseId);
        if (schoolClassCourseRepository.existsByClasses_IdAndCourses_Id(classId, courseId)) {
            SchoolClassCourse relationToDelete
                    = schoolClassCourseRepository.findByClasses_IdAndCourses_Id(
                    classId,
                    courseId);
            schoolClassCourseRepository.delete(relationToDelete);
        } else {
            throw new ConflictException("Course not linked to this class");
        }
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('coach')")
    public List<CourseSummaryResponseDto> getCoursesNotLinkedToClass(Long classId) {
        if (!schoolClassRepository.existsById(classId)) {
            throw new ClassNotFoundException(classId);
        }
        return schoolClassCourseRepository.findAllNotLinkedToClass(classId)
                                          .stream()
                                          .map(course -> new CourseSummaryResponseDto(
                                                  course.getId(),
                                                  course.getName(),
                                                  courseModuleRepository.countByCourse_Id(course.getId())))
                                          .toList();
    }
}
