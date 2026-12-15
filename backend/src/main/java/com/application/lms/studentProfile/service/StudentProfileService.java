package com.application.lms.studentProfile.service;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.classEnrollment.repository.ClassEnrollmentRepository;
import com.application.lms.codelab.repository.CodelabRepository;
import com.application.lms.codelabProgress.dtos.CourseProgressDto;
import com.application.lms.codelabProgress.dtos.ModuleProgressDto;
import com.application.lms.codelabProgress.dtos.StudentProgressOverviewDto;
import com.application.lms.codelabProgress.dtos.SubModuleProgressDto;
import com.application.lms.codelabProgress.repository.CodelabProgressRepository;
import com.application.lms.codelabProgress.service.CodelabProgressService;
import com.application.lms.exception.CoachDirectoryUnavailableException;
import com.application.lms.exception.notFound.EnrollmentNotFoundException;
import com.application.lms.exception.notFound.StudentNotFoundException;
import com.application.lms.exception.notFound.SubModuleNotFoundException;
import com.application.lms.keycloak.CoachDirectory;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClass.repository.SchoolClassRepository;
import com.application.lms.schoolClassCourse.repository.SchoolClassCourseRepository;
import com.application.lms.studentProfile.dtos.CurrentClassProgressDto;
import com.application.lms.studentProfile.dtos.PastClassDto;
import com.application.lms.studentProfile.dtos.ProfileCourseDto;
import com.application.lms.studentProfile.dtos.ProgressState;
import com.application.lms.studentProfile.dtos.StudentCodelabDto;
import com.application.lms.studentProfile.dtos.StudentProfileDto;
import com.application.lms.studentProfile.dtos.SubModuleActivity;
import com.application.lms.user.domain.User;
import com.application.lms.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class StudentProfileService {

    private static final Logger logger = LoggerFactory.getLogger(StudentProfileService.class);

    private final UserRepository userRepository;
    private final ClassEnrollmentRepository classEnrollmentRepository;
    private final CodelabProgressRepository codelabProgressRepository;
    private final CodelabProgressService codelabProgressService;
    private final FinalAverageService finalAverageService;
    private final SchoolClassRepository schoolClassRepository;
    private final SchoolClassCourseRepository schoolClassCourseRepository;
    private final CodelabRepository codelabRepository;
    private final CoachDirectory coachDirectory;
    private final Clock clock;

    public StudentProfileService(UserRepository userRepository,
                                 ClassEnrollmentRepository classEnrollmentRepository,
                                 CodelabProgressRepository codelabProgressRepository,
                                 CodelabProgressService codelabProgressService,
                                 FinalAverageService finalAverageService,
                                 SchoolClassRepository schoolClassRepository,
                                 SchoolClassCourseRepository schoolClassCourseRepository,
                                 CodelabRepository codelabRepository,
                                 CoachDirectory coachDirectory,
                                 Clock clock) {
        this.userRepository = userRepository;
        this.classEnrollmentRepository = classEnrollmentRepository;
        this.codelabProgressRepository = codelabProgressRepository;
        this.codelabProgressService = codelabProgressService;
        this.finalAverageService = finalAverageService;
        this.schoolClassRepository = schoolClassRepository;
        this.schoolClassCourseRepository = schoolClassCourseRepository;
        this.codelabRepository = codelabRepository;
        this.coachDirectory = coachDirectory;
        this.clock = clock;
    }

    public StudentProfileDto getProfile(Long studentId) {
        User student = userRepository.findById(studentId)
                                     .orElseThrow(() -> new StudentNotFoundException(studentId.toString()));
        List<ClassEnrollment> enrollments = findEnrollments(student);
        return toProfile(student, isCoach(student, enrollments), enrollments);
    }

    /** The profile of the logged in student. */
    public StudentProfileDto getMyProfile(String keycloakId) {
        User student = findByKeycloakId(keycloakId);
        return toProfile(student, false, findEnrollments(student));
    }

    private StudentProfileDto toProfile(User student, boolean coach, List<ClassEnrollment> enrollments) {
        return new StudentProfileDto(student.getId(), student.getEmail(), student.getDisplayName(), coach,
                                     findCurrent(enrollments).map(this::toCurrentClass).orElse(null),
                                     toPastClasses(enrollments));
    }

    /** The codelabs of one submodule, with the status of the student in their current class. */
    public List<StudentCodelabDto> getCodelabs(Long studentId, Long subModuleId) {
        ClassEnrollment current = findCurrent(classEnrollmentRepository.findAllByStudent_IdOrderByIdDesc(studentId))
                .orElseThrow(() -> new EnrollmentNotFoundException(studentId.toString()));
        return codelabProgressRepository.findCodelabsOfSubModule(current.getId(), subModuleId);
    }

    /**
     * The codelabs of one submodule for the logged in student, all with a progressId.
     * Progress rows are made when a student enrolls, so a codelab that was added later has none:
     * it is made here, otherwise the student could never mark that codelab as done.
     */
    @Transactional
    public List<StudentCodelabDto> getMyCodelabs(String keycloakId, Long subModuleId) {
        ClassEnrollment current = findCurrent(findEnrollments(findByKeycloakId(keycloakId)))
                .orElseThrow(() -> new EnrollmentNotFoundException(keycloakId));
        boolean inClass = schoolClassCourseRepository.findStructureOfClass(current.getSchoolClass().getId())
                                                     .stream()
                                                     .anyMatch(row -> subModuleId.equals(row.subModuleId()));
        if (!inClass) {
            throw new SubModuleNotFoundException(subModuleId);
        }

        List<StudentCodelabDto> codelabs = codelabProgressRepository.findCodelabsOfSubModule(current.getId(), subModuleId);
        List<Long> withoutProgress = codelabs.stream()
                                             .filter(codelab -> codelab.progressId() == null)
                                             .map(StudentCodelabDto::id)
                                             .toList();
        if (withoutProgress.isEmpty()) {
            return codelabs;
        }
        codelabRepository.findAllById(withoutProgress)
                         .forEach(codelab -> codelabProgressService.createCodelabsProgress(current, codelab));
        return codelabProgressRepository.findCodelabsOfSubModule(current.getId(), subModuleId);
    }

    private User findByKeycloakId(String keycloakId) {
        return userRepository.findByKeycloakId(keycloakId)
                             .orElseThrow(() -> new StudentNotFoundException(keycloakId));
    }

    private List<ClassEnrollment> findEnrollments(User student) {
        return classEnrollmentRepository.findAllByStudent_IdOrderByIdDesc(student.getId());
    }

    /**
     * Roles are only known by Keycloak. It is a slow call, so it is only made when our own data does not
     * give the answer: for a user who does not coach a class and was never enrolled in one.
     */
    private boolean isCoach(User user, List<ClassEnrollment> enrollments) {
        if (schoolClassRepository.existsByCoaches_Id(user.getId())) {
            return true;
        }
        if (!enrollments.isEmpty()) {
            return false;
        }
        try {
            return coachDirectory.findCoaches()
                                 .stream()
                                 .anyMatch(coach -> coach.keycloakId().equals(user.getKeycloakId()));
        } catch (CoachDirectoryUnavailableException exception) {
            logger.warn("Could not check if user {} is a coach: {}", user.getId(), exception.getMessage());
            return false;
        }
    }

    private Optional<ClassEnrollment> findCurrent(List<ClassEnrollment> enrollments) {
        return enrollments.stream()
                          .filter(enrollment -> enrollment.getLeftAt() == null)
                          .filter(enrollment -> !hasEnded(enrollment.getSchoolClass()))
                          .findFirst();
    }

    private CurrentClassProgressDto toCurrentClass(ClassEnrollment enrollment) {
        SchoolClass schoolClass = enrollment.getSchoolClass();
        StudentProgressOverviewDto progress = codelabProgressService.calculateStudentProgress(
                schoolClass.getId(), enrollment.getStudent().getId());
        Map<Long, LocalDateTime> activity = codelabProgressRepository
                .findLastActivityPerSubModule(enrollment.getId())
                .stream()
                .collect(Collectors.toMap(SubModuleActivity::subModuleId, SubModuleActivity::lastActivityAt));
        List<ProfileCourseDto> courses = progress.courses()
                                                 .stream()
                                                 .map(course -> toProfileCourse(course, progress, activity))
                                                 .toList();
        return new CurrentClassProgressDto(enrollment.getId(), schoolClass.getId(), schoolClass.getName(),
                                           schoolClass.getStartDate(), schoolClass.getEndDate(),
                                           schoolClass.isRunningOn(LocalDate.now(clock)),
                                           progress.done(), progress.total(), progress.percentage(),
                                           courses, progress.modules(), progress.subModules());
    }

    private ProfileCourseDto toProfileCourse(CourseProgressDto course,
                                             StudentProgressOverviewDto progress,
                                             Map<Long, LocalDateTime> activity) {
        Set<Long> moduleIds = progress.modules()
                                      .stream()
                                      .filter(module -> module.courseId().equals(course.id()))
                                      .map(ModuleProgressDto::id)
                                      .collect(Collectors.toSet());
        LocalDateTime lastActivityAt = progress.subModules()
                                               .stream()
                                               .filter(subModule -> moduleIds.contains(subModule.moduleId()))
                                               .map(SubModuleProgressDto::id)
                                               .map(activity::get)
                                               .filter(Objects::nonNull)
                                               .max(Comparator.naturalOrder())
                                               .orElse(null);
        return new ProfileCourseDto(course.id(), course.name(), moduleIds.size(),
                                    course.done(), course.total(), course.percentage(),
                                    stateOf(course, lastActivityAt), lastActivityAt);
    }

    private ProgressState stateOf(CourseProgressDto course, LocalDateTime lastActivityAt) {
        if (course.total() > 0 && course.done() == course.total()) {
            return ProgressState.DONE;
        }
        return lastActivityAt == null ? ProgressState.NOT_STARTED : ProgressState.IN_PROGRESS;
    }

    private List<PastClassDto> toPastClasses(List<ClassEnrollment> enrollments) {
        Set<Long> listedClassIds = new HashSet<>();
        return enrollments.stream()
                          .filter(enrollment -> hasEnded(enrollment.getSchoolClass()))
                          .filter(this::attended)
                          // a student who left and rejoined: only the newest enrollment
                          .filter(enrollment -> listedClassIds.add(enrollment.getSchoolClass().getId()))
                          .sorted(Comparator.comparing((ClassEnrollment enrollment) ->
                                                               enrollment.getSchoolClass().getEndDate())
                                            .reversed())
                          .map(this::toPastClass)
                          .toList();
    }

    private PastClassDto toPastClass(ClassEnrollment enrollment) {
        SchoolClass schoolClass = enrollment.getSchoolClass();
        return new PastClassDto(schoolClass.getId(), schoolClass.getName(),
                                schoolClass.getStartDate(), schoolClass.getEndDate(),
                                finalAverageService.getFinalAverage(enrollment));
    }

    /** False for a student who picked another class before this one started. */
    private boolean attended(ClassEnrollment enrollment) {
        return enrollment.getLeftAt() == null
               || enrollment.getLeftAt().isAfter(enrollment.getSchoolClass().getStartDate());
    }

    /** Same rule as the PAST status of a class. */
    private boolean hasEnded(SchoolClass schoolClass) {
        return schoolClass.getEndDate().isBefore(LocalDate.now(clock));
    }
}
