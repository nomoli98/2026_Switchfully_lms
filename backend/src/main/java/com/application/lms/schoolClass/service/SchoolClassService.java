package com.application.lms.schoolClass.service;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.classEnrollment.repository.ClassEnrollmentRepository;
import com.application.lms.exception.notFound.ClassNotFoundException;
import com.application.lms.exception.notFound.CoachNotFoundException;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClass.domain.Status;
import com.application.lms.schoolClass.dtos.*;
import com.application.lms.schoolClass.mappers.SchoolClassMapper;
import com.application.lms.schoolClass.repository.SchoolClassRepository;
import com.application.lms.schoolClassCourse.repository.SchoolClassCourseRepository;
import com.application.lms.user.domain.User;
import com.application.lms.user.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Transactional
@Service
public class SchoolClassService {

    private final SchoolClassRepository schoolClassRepository;
    private final UserRepository userRepository;
    private final ClassEnrollmentRepository classEnrollmentRepository;
    private final SchoolClassCourseRepository schoolClassCourseRepository;
    private final SchoolClassMapper schoolClassMapper;

    private final Clock clock;

    public SchoolClassService(SchoolClassRepository schoolClassRepository,
                              UserRepository userRepository,
                              ClassEnrollmentRepository classEnrollmentRepository,
                              SchoolClassCourseRepository schoolClassCourseRepository,
                              SchoolClassMapper schoolClassMapper,
                              Clock clock) {
        this.schoolClassRepository = schoolClassRepository;
        this.userRepository = userRepository;
        this.classEnrollmentRepository = classEnrollmentRepository;
        this.schoolClassCourseRepository = schoolClassCourseRepository;
        this.schoolClassMapper = schoolClassMapper;
        this.clock = clock;
    }

    @PreAuthorize("hasAuthority('coach')")
    public List<SchoolClassSummaryResponseDto> getAllClassesByCoach(String keycloakId) {
        getCoachByKeycloak(keycloakId);
        List<SchoolClassSummaryResponseDto> responseClasses = new ArrayList<>();
        List<SchoolClass> classes = schoolClassRepository.findAllByCoachesKeycloakId(keycloakId);

        for (SchoolClass schoolClass : classes) {
            Long studentCount = classEnrollmentRepository.countBySchoolClass_IdAndLeftAtIsNull(
                    schoolClass.getId());
            Long courseCount = schoolClassCourseRepository.countByClasses_Id(schoolClass.getId());
            int coachCount = schoolClass.getCoaches().size();
            Status status = Status.ACTIVE;
            if (schoolClass.getEndDate().isBefore(LocalDate.now(clock))) {
                status = Status.PAST;
            }
            if (schoolClass.getStartDate().isAfter(LocalDate.now(clock))) {
                status = Status.FUTURE;
            }
            SchoolClassSummaryResponseDto responseClass
                    = schoolClassMapper.toSummaryDto(schoolClass,
                                                     studentCount,
                                                     courseCount,
                                                     coachCount,
                                                     status);
            responseClasses.add(responseClass);
        }
        return responseClasses;
    }

    @PreAuthorize("hasAuthority('coach')")
    public List<SchoolClassSummaryResponseDto> getAllClasses() {
        List<SchoolClassSummaryResponseDto> responseClasses = new ArrayList<>();
        List<SchoolClass> classes = schoolClassRepository.findAll(Sort.by("startDate"));

        for (SchoolClass schoolClass : classes) {
            Long studentCount = classEnrollmentRepository.countBySchoolClass_IdAndLeftAtIsNull(
                    schoolClass.getId());
            Long courseCount = schoolClassCourseRepository.countByClasses_Id(schoolClass.getId());
            int coachCount = schoolClass.getCoaches().size();
            Status status = Status.ACTIVE;
            if (schoolClass.getEndDate().isBefore(LocalDate.now(clock))) {
                status = Status.PAST;
            }
            if (schoolClass.getStartDate().isAfter(LocalDate.now(clock))) {
                status = Status.FUTURE;
            }
            SchoolClassSummaryResponseDto responseClass
                    = schoolClassMapper.toSummaryDto(schoolClass,
                                                     studentCount,
                                                     courseCount,
                                                     coachCount,
                                                     status);
            responseClasses.add(responseClass);
        }
        return responseClasses;
    }

    @PreAuthorize("hasAuthority('coach')")
    public SchoolClassResponseDto createSchoolClass(SchoolClassRequestDto requestDto,
                                                    String keycloakId) {
        User coach = getCoachByKeycloak(keycloakId);
        SchoolClass newClass = schoolClassMapper.toDomain(requestDto, Set.of(coach));
        return schoolClassMapper.toDto(schoolClassRepository.save(newClass));
    }

    @PreAuthorize("hasAuthority('student')")
    public List<SchoolClassResponseDto> getAllFutureClasses() {
        return schoolClassMapper.toDto(schoolClassRepository.findAllByStartDateAfter(LocalDate.now(clock)));
    }

    private User getCoachByKeycloak(String keycloakId) {
        return userRepository.findByKeycloakId(keycloakId)
                             .orElseThrow(() -> new CoachNotFoundException(keycloakId));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyAuthority('coach', 'student')")
    public SchoolClassResponseDto getClassById(Long classId) {
        SchoolClass schoolClass = findById(classId);
        return schoolClassMapper.toDto(schoolClass);
    }

    @PreAuthorize("hasAuthority('coach')")
    public SchoolClassResponseDto updateClass(Long classId, UpdateClassNameRequestDto updateDto) {
        SchoolClass schoolClass = findById(classId);
        schoolClass.changeName(updateDto.name().trim());
        return schoolClassMapper.toDto(schoolClass);
    }

    private SchoolClass findById(Long classId) {
        return schoolClassRepository.findById(classId)
                                    .orElseThrow(() -> new ClassNotFoundException(classId));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyAuthority('coach', 'student')")
    public SchoolClassOverviewResponseDto getClassOverviewById(Long classId) {
        SchoolClass schoolClass = findById(classId);
        List<User> students = classEnrollmentRepository
                .findAllBySchoolClass_IdAndLeftAtIsNull(classId)
                .stream()
                .map(ClassEnrollment::getStudent)
                .toList();
        return schoolClassMapper.toOverviewDto(schoolClass, students);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('student')")
    public List<SchoolClassSummaryResponseDto> getAllClassesByStudent(String keycloakId) {
        List<SchoolClass> classes = classEnrollmentRepository.findAllByStudent_KeycloakId(keycloakId)
                                                             .stream()
                                                             .filter(this::wasActuallyFollowed)
                                                             .map(ClassEnrollment::getSchoolClass)
                                                             .distinct()
                                                             .sorted(Comparator.comparing(SchoolClass::getStartDate))
                                                             .toList();
        return toSummaryDtos(classes);
    }

    private boolean wasActuallyFollowed(ClassEnrollment enrollment) {
        return enrollment.getLeftAt() == null
                || enrollment.getLeftAt().isAfter(enrollment.getSchoolClass().getStartDate());
    }

    private List<SchoolClassSummaryResponseDto> toSummaryDtos(List<SchoolClass> classes) {
        return classes.stream().map(this::toSummaryDto).toList();
    }

    private SchoolClassSummaryResponseDto toSummaryDto(SchoolClass schoolClass) {
        Long studentCount = classEnrollmentRepository.countBySchoolClass_IdAndLeftAtIsNull(schoolClass.getId());
        Long courseCount = schoolClassCourseRepository.countByClasses_Id(schoolClass.getId());
        int coachCount = schoolClass.getCoaches().size();
        return schoolClassMapper.toSummaryDto(schoolClass,
                                              studentCount,
                                              courseCount,
                                              coachCount,
                                              statusOf(schoolClass));
    }

    private Status statusOf(SchoolClass schoolClass) {
        LocalDate today = LocalDate.now(clock);
        if (schoolClass.getEndDate().isBefore(today)) {
            return Status.PAST;
        }
        if (schoolClass.getStartDate().isAfter(today)) {
            return Status.FUTURE;
        }
        return Status.ACTIVE;
    }
}
