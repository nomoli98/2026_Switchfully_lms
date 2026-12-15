package com.application.lms.codelabProgress.service;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.classEnrollment.repository.ClassEnrollmentRepository;
import com.application.lms.codelab.domain.Codelab;
import com.application.lms.codelab.repository.CodelabRepository;
import com.application.lms.codelabProgress.domain.CodelabProgress;
import com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum;
import com.application.lms.codelabProgress.dtos.*;
import com.application.lms.codelabProgress.mapper.CodelabProgressMapper;
import com.application.lms.codelabProgress.repository.CodelabProgressRepository;
import com.application.lms.exception.ConflictException;
import com.application.lms.exception.notFound.ClassNotFoundException;
import com.application.lms.exception.notFound.CodelabProgressNotFoundException;
import com.application.lms.exception.notFound.EnrollmentNotFoundException;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClass.repository.SchoolClassRepository;
import com.application.lms.schoolClassCourse.repository.SchoolClassCourseRepository;
import jakarta.validation.Valid;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.application.lms.codelabProgress.utils.AveragesCodelabsProgress.toPercentage;

@Transactional
@Service
@Validated
public class CodelabProgressService {

    static final String CLASS_NOT_RUNNING_MESSAGE = "A codelab status can only be changed while the class is running";

    private static final CodelabProgressStatusEnum DONE = CodelabProgressStatusEnum.DONE;

    private final CodelabRepository codelabRepository;
    private final CodelabProgressRepository codelabProgressRepository;
    private final ClassEnrollmentRepository classEnrollmentRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final SchoolClassCourseRepository schoolClassCourseRepository;
    private final CodelabProgressMapper codelabProgressMapper;
    private final Clock clock;

    public CodelabProgressService(CodelabRepository codelabRepository,
                                  CodelabProgressRepository codelabProgressRepository,
                                  ClassEnrollmentRepository classEnrollmentRepository,
                                  SchoolClassRepository schoolClassRepository,
                                  SchoolClassCourseRepository schoolClassCourseRepository,
                                  CodelabProgressMapper codelabProgressMapper, Clock clock) {
        this.codelabRepository = codelabRepository;
        this.codelabProgressRepository = codelabProgressRepository;
        this.classEnrollmentRepository = classEnrollmentRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.schoolClassCourseRepository = schoolClassCourseRepository;
        this.codelabProgressMapper = codelabProgressMapper;
        this.clock = clock;
    }

    public void createCodelabsProgress(ClassEnrollment enrollment, Codelab codelab) {
        CodelabProgress progress = new CodelabProgress(
                enrollment, codelab, CodelabProgressStatusEnum.NOT_STARTED, LocalDateTime.now(clock)
        );
        codelabProgressRepository.save(progress);
    }

    @PreAuthorize("hasAuthority('student')")
    public CodelabProgressResponseDto updateCodelabProgress(Long codelabProgressId,
                                                            String studentKeycloakId,
                                                            CodelabProgressUpdateRequestDto requestDto) {
        CodelabProgress existingCodelabProgress = codelabProgressRepository
                .findById(codelabProgressId)
                .orElseThrow(() -> new CodelabProgressNotFoundException(codelabProgressId));

        if (!existingCodelabProgress.belongsTo(studentKeycloakId)) {
            throw new AccessDeniedException("Student " + studentKeycloakId
                    + " cannot change codelab progress " + codelabProgressId);
        }

        checkCanBeChanged(existingCodelabProgress.getClassEnrollment());
        existingCodelabProgress.changeStatus(requestDto.statusEnum(), LocalDateTime.now(clock));
        return codelabProgressMapper.toDto(existingCodelabProgress);
    }

    private void checkCanBeChanged(ClassEnrollment enrollment) {
        if (enrollment.getLeftAt() != null || !enrollment.getSchoolClass().isRunningOn(LocalDate.now(clock))) {
            throw new ConflictException(CLASS_NOT_RUNNING_MESSAGE);
        }
    }

    @PreAuthorize("hasAuthority('coach')")
    public List<CodelabProgressResponseDto> getAllProgressesByStudent(Long studentId) {
        List<CodelabProgress> progresses
                = codelabProgressRepository.getAllByClassEnrollment_Student_Id(studentId);
        return progresses.stream().map(codelabProgressMapper::toDto).toList();
    }

    @PreAuthorize("hasAuthority('student')")
    public List<CodelabProgressResponseDto> getAllProgressesByStudentKeycloakId(String studentId) {
        List<CodelabProgress> progresses
                = codelabProgressRepository.getAllByClassEnrollment_Student_KeycloakId(studentId);
        return progresses.stream().map(codelabProgressMapper::toDto).toList();
    }

    @PreAuthorize("hasAuthority('coach')")
    public List<CodelabProgressResponseDto> getAllProgressesByCoach(Long coachId) {
        List<CodelabProgress> progresses
                = codelabProgressRepository.getAllByClassEnrollment_SchoolClass_Coaches_IdAndClassEnrollment_LeftAtIsNull(
                coachId);
        return progresses.stream().map(codelabProgressMapper::toDto).toList();
    }

    @PreAuthorize("hasAuthority('coach')")
    public List<CodelabProgressResponseDto> getAllProgressesByCoachKeycloakId(String coachId) {
        List<CodelabProgress> progresses
                = codelabProgressRepository.findDistinctByClassEnrollment_SchoolClass_Coaches_KeycloakIdAndClassEnrollment_LeftAtIsNull(
                coachId);
        return progresses.stream().map(codelabProgressMapper::toDto).toList();
    }

    @PreAuthorize("hasAuthority('coach')")
    public List<CodelabProgressResponseDto> getAllProgressesByCodelabs(Long codelabId) {
        List<CodelabProgress> progresses
                = codelabProgressRepository.getAllByCodelab_IdAndClassEnrollment_LeftAtIsNullOrderByClassEnrollment_SchoolClass_NameAsc(
                codelabId);
        return progresses.stream().map(codelabProgressMapper::toDto).toList();
    }

    @PreAuthorize("hasAuthority('coach')")
    public List<CodelabProgressResponseDto> getAllProgressesBySchoolClass(Long schoolClassId) {
        List<CodelabProgress> progresses
                = codelabProgressRepository.getAllByClassEnrollment_SchoolClass_IdAndClassEnrollment_LeftAtIsNull(
                schoolClassId);
        return progresses.stream().map(codelabProgressMapper::toDto).toList();
    }

    @PreAuthorize("hasAuthority('coach')")
    public List<ClassProgressDto> getProgressOfCoachClasses(String coachKeycloakId) {
        return schoolClassRepository.findAllByCoachesKeycloakId(coachKeycloakId)
                .stream()
                .map(this::buildClassProgress)
                .toList();
    }

    @PreAuthorize("hasAuthority('coach')")
    public ClassProgressDto getClassProgress(Long classId) {
        SchoolClass schoolClass = schoolClassRepository.findById(classId)
                .orElseThrow(() -> new ClassNotFoundException(classId));
        return buildClassProgress(schoolClass);
    }

    private ClassProgressDto buildClassProgress(SchoolClass schoolClass) {
        Long classId = schoolClass.getId();
        Map<Long, Long> totals = totalsPerSubModule(classId);
        long classTotal = sum(totals.values());

        Map<Long, Long> donePerStudent = new HashMap<>();
        for (StudentSubModuleDoneCount row : codelabProgressRepository.countPerStudentAndSubModule(classId, DONE)) {
            if (totals.containsKey(row.subModuleId())) {
                donePerStudent.merge(row.studentId(), row.count(), Long::sum);
            }
        }

        List<StudentProgressDto> students = classEnrollmentRepository
                .findAllBySchoolClass_IdAndLeftAtIsNull(classId)
                .stream()
                .map(ClassEnrollment::getStudent)
                .map(student -> new StudentProgressDto(
                        student.getId(),
                        student.getDisplayName(),
                        toPercentage(donePerStudent.getOrDefault(student.getId(), 0L), classTotal)))
                .sorted(Comparator.comparing(StudentProgressDto::displayName))
                .toList();

        int average = (int) Math.round(students.stream()
                .mapToInt(StudentProgressDto::percentage)
                .average()
                .orElse(0));

        return new ClassProgressDto(classId, schoolClass.getName(), average, students);
    }

    @PreAuthorize("hasAuthority('student')")
    public StudentProgressOverviewDto getMyProgress(String studentKeycloakId) {
        ClassEnrollment enrollment = classEnrollmentRepository
                .findByStudent_KeycloakIdAndLeftAtIsNull(studentKeycloakId)
                .orElseThrow(() -> new EnrollmentNotFoundException(studentKeycloakId));
        return calculateStudentProgress(enrollment.getSchoolClass().getId(), enrollment.getStudent().getId());
    }

    @PreAuthorize("hasAuthority('coach')")
    public StudentProgressOverviewDto getStudentProgress(Long classId, Long studentId) {
        return calculateStudentProgress(classId, studentId);
    }

    /**
     * For other services only: there is no role check here, because both a coach and the student themselves
     * can see this progress. The caller must check who is allowed to see this student.
     */
    public StudentProgressOverviewDto calculateStudentProgress(Long classId, Long studentId) {
        Map<Long, Long> totals = totalsPerSubModule(classId);
        Map<Long, Long> done = codelabProgressRepository
                .countPerSubModuleForStudent(classId, studentId, DONE)
                .stream()
                .collect(Collectors.toMap(StudentSubModuleDoneCount::subModuleId,
                        StudentSubModuleDoneCount::count));
        List<ClassStructureRow> structure = schoolClassCourseRepository.findStructureOfClass(classId);

        List<CourseProgressDto> courses = new ArrayList<>();
        List<ModuleProgressDto> modules = new ArrayList<>();
        Map<Long, SubModuleProgressDto> subModules = new LinkedHashMap<>();

        for (List<ClassStructureRow> courseRows : groupInOrder(structure, ClassStructureRow::courseId)) {
            long courseDone = 0;
            long courseTotal = 0;
            List<ClassStructureRow> moduleRowsOfCourse = courseRows.stream()
                    .filter(row -> row.moduleId() != null)
                    .toList();

            for (List<ClassStructureRow> moduleRows : groupInOrder(moduleRowsOfCourse, ClassStructureRow::moduleId)) {
                long moduleDone = 0;
                long moduleTotal = 0;

                for (ClassStructureRow row : moduleRows) {
                    if (row.subModuleId() == null) {
                        continue;
                    }
                    long subDone = done.getOrDefault(row.subModuleId(), 0L);
                    long subTotal = totals.getOrDefault(row.subModuleId(), 0L);
                    // a module can be in two courses: list each of its submodules only once
                    subModules.putIfAbsent(row.subModuleId(),
                            new SubModuleProgressDto(row.subModuleId(), row.subModuleName(),
                                    row.moduleId(), subDone, subTotal,
                                    toPercentage(subDone, subTotal)));
                    moduleDone += subDone;
                    moduleTotal += subTotal;
                }

                ClassStructureRow module = moduleRows.get(0);
                modules.add(new ModuleProgressDto(module.moduleId(), module.moduleName(), module.courseId(),
                        moduleDone, moduleTotal, toPercentage(moduleDone, moduleTotal)));
                courseDone += moduleDone;
                courseTotal += moduleTotal;
            }

            ClassStructureRow course = courseRows.get(0);
            courses.add(new CourseProgressDto(course.courseId(), course.courseName(),
                    courseDone, courseTotal, toPercentage(courseDone, courseTotal)));
        }

        long classTotal = sum(totals.values());
        long classDone = done.entrySet()
                .stream()
                .filter(entry -> totals.containsKey(entry.getKey()))
                .mapToLong(Map.Entry::getValue)
                .sum();

        return new StudentProgressOverviewDto(studentId, classId, classDone, classTotal,
                toPercentage(classDone, classTotal),
                courses, modules, List.copyOf(subModules.values()));
    }

    private Map<Long, Long> totalsPerSubModule(Long classId) {
        return codelabRepository.countPerSubModuleInClass(classId)
                .stream()
                .collect(Collectors.toMap(SubModuleCodelabCount::subModuleId,
                        SubModuleCodelabCount::count));
    }

    private long sum(Collection<Long> values) {
        return values.stream().mapToLong(Long::longValue).sum();
    }

    private static <K> Collection<List<ClassStructureRow>> groupInOrder(List<ClassStructureRow> rows,
                                                                        Function<ClassStructureRow, K> key) {
        return rows.stream()
                .collect(Collectors.groupingBy(key, LinkedHashMap::new, Collectors.toList()))
                .values();
    }

    @PreAuthorize("hasAuthority('student')")
    public CodelabProgressResponseDto updateMyCodelabProgress(Long codelabId, String studentKeycloakId,
                                                              @Valid CodelabProgressUpdateRequestDto requestDto) {
        CodelabProgress progress = codelabProgressRepository
                .findByCodelab_IdAndClassEnrollment_Student_KeycloakIdAndClassEnrollment_LeftAtIsNull(
                        codelabId, studentKeycloakId)
                .orElseThrow(() -> CodelabProgressNotFoundException.forCodelabInCurrentClass(codelabId));
        progress.changeStatus(requestDto.statusEnum(), LocalDateTime.now(clock));
        return codelabProgressMapper.toDto(progress);
    }
}
