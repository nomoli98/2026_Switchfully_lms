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
import com.application.lms.exception.notFound.ClassNotFoundException;
import com.application.lms.exception.notFound.CodelabProgressNotFoundException;
import com.application.lms.exception.notFound.EnrollmentNotFoundException;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClass.repository.SchoolClassRepository;
import com.application.lms.schoolClassCourse.repository.SchoolClassCourseRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static com.application.lms.codelabProgress.utils.AveragesCodelabsProgress.toPercentage;

@Transactional
@Service
@Validated
public class CodelabProgressService {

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

        existingCodelabProgress.changeStatus(requestDto.statusEnum(), LocalDateTime.now(clock));
        return codelabProgressMapper.toDto(existingCodelabProgress);
    }

    public List<CodelabProgressResponseDto> getAllProgressesByStudent(Long studentId) {
        List<CodelabProgress> progresses
                = codelabProgressRepository.getAllByClassEnrollment_Student_Id(studentId);
        return progresses.stream().map(codelabProgressMapper::toDto).toList();
    }

    public List<CodelabProgressResponseDto> getAllProgressesByStudentKeycloakId(String studentId) {
        List<CodelabProgress> progresses
                = codelabProgressRepository.getAllByClassEnrollment_Student_KeycloakId(studentId);
        return progresses.stream().map(codelabProgressMapper::toDto).toList();
    }

    public List<CodelabProgressResponseDto> getAllProgressesByCoach(Long coachId) {
        List<CodelabProgress> progresses
                = codelabProgressRepository.getAllByClassEnrollment_SchoolClass_Coaches_IdAndClassEnrollment_LeftAtIsNull(
                coachId);
        return progresses.stream().map(codelabProgressMapper::toDto).toList();
    }

    public List<CodelabProgressResponseDto> getAllProgressesByCoachKeycloakId(String coachId) {
        List<CodelabProgress> progresses
                = codelabProgressRepository.findDistinctByClassEnrollment_SchoolClass_Coaches_KeycloakIdAndClassEnrollment_LeftAtIsNull(
                coachId);
        return progresses.stream().map(codelabProgressMapper::toDto).toList();
    }

    public List<CodelabProgressResponseDto> getAllProgressesByCodelabs(Long codelabId) {
        List<CodelabProgress> progresses
                = codelabProgressRepository.getAllByCodelab_IdAndClassEnrollment_LeftAtIsNullOrderByClassEnrollment_SchoolClass_NameAsc(
                codelabId);
        return progresses.stream().map(codelabProgressMapper::toDto).toList();
    }

    public List<CodelabProgressResponseDto> getAllProgressesBySchoolClass(Long schoolClassId) {
        List<CodelabProgress> progresses
                = codelabProgressRepository.getAllByClassEnrollment_SchoolClass_IdAndClassEnrollment_LeftAtIsNull(
                schoolClassId);
        return progresses.stream().map(codelabProgressMapper::toDto).toList();
    }
// ---------- Coach dashboard ----------

    public List<ClassProgressDto> getProgressOfCoachClasses(String coachKeycloakId) {
        return schoolClassRepository.findAllByCoachesKeycloakId(coachKeycloakId)
                                    .stream()
                                    .map(this::buildClassProgress)
                                    .toList();
    }

    // ---------- Class details ----------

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

    // ---------- Student overview ----------

    public StudentProgressOverviewDto getMyProgress(String studentKeycloakId) {
        ClassEnrollment enrollment = classEnrollmentRepository
                .findByStudent_KeycloakIdAndLeftAtIsNull(studentKeycloakId)
                .orElseThrow(() -> new EnrollmentNotFoundException(studentKeycloakId));
        return getStudentProgress(enrollment.getSchoolClass().getId(), enrollment.getStudent().getId());
    }

    public StudentProgressOverviewDto getStudentProgress(Long classId, Long studentId) {
        Map<Long, Long> totals = totalsPerSubModule(classId);
        Map<Long, Long> done = codelabProgressRepository
                .countPerSubModuleForStudent(classId, studentId, DONE)
                .stream()
                .collect(Collectors.toMap(StudentSubModuleDoneCount::subModuleId,
                                          StudentSubModuleDoneCount::count));

        Map<Long, List<ClassStructureRow>> rowsPerCourse = schoolClassCourseRepository
                .findStructureOfClass(classId)
                .stream()
                .collect(Collectors.groupingBy(ClassStructureRow::courseId,
                                               LinkedHashMap::new,
                                               Collectors.toList()));

        List<CourseProgressDto> courses = rowsPerCourse.values()
                                                       .stream()
                                                       .map(rows -> toCourseProgress(rows, totals, done))
                                                       .toList();

        long classTotal = sum(totals.values());
        long classDone = done.entrySet()
                             .stream()
                             .filter(entry -> totals.containsKey(entry.getKey()))
                             .mapToLong(Map.Entry::getValue)
                             .sum();

        return new StudentProgressOverviewDto(studentId, classId, classDone, classTotal,
                                              toPercentage(classDone, classTotal), courses);
    }

    private CourseProgressDto toCourseProgress(List<ClassStructureRow> rows,
                                               Map<Long, Long> totals,
                                               Map<Long, Long> done) {
        ClassStructureRow course = rows.get(0);
        List<ModuleProgressDto> modules = rows.stream()
                                              .filter(row -> row.moduleId() != null)
                                              .collect(Collectors.groupingBy(ClassStructureRow::moduleId,
                                                                             LinkedHashMap::new,
                                                                             Collectors.toList()))
                                              .values()
                                              .stream()
                                              .map(moduleRows -> toModuleProgress(moduleRows, totals, done))
                                              .toList();

        long courseDone = modules.stream().mapToLong(ModuleProgressDto::done).sum();
        long courseTotal = modules.stream().mapToLong(ModuleProgressDto::total).sum();
        return new CourseProgressDto(course.courseId(), course.courseName(), courseDone, courseTotal,
                                     toPercentage(courseDone, courseTotal), modules);
    }

    private ModuleProgressDto toModuleProgress(List<ClassStructureRow> rows,
                                               Map<Long, Long> totals,
                                               Map<Long, Long> done) {
        ClassStructureRow module = rows.get(0);
        List<SubModuleProgressDto> subModules = rows.stream()
                                                    .filter(row -> row.subModuleId() != null)
                                                    .map(row -> {
                                                        long subTotal = totals.getOrDefault(row.subModuleId(), 0L);
                                                        long subDone = done.getOrDefault(row.subModuleId(), 0L);
                                                        return new SubModuleProgressDto(row.subModuleId(),
                                                                                        row.subModuleName(),
                                                                                        subDone, subTotal,
                                                                                        toPercentage(subDone, subTotal));
                                                    })
                                                    .toList();

        long moduleDone = subModules.stream().mapToLong(SubModuleProgressDto::done).sum();
        long moduleTotal = subModules.stream().mapToLong(SubModuleProgressDto::total).sum();
        return new ModuleProgressDto(module.moduleId(), module.moduleName(), moduleDone, moduleTotal,
                                     toPercentage(moduleDone, moduleTotal), subModules);
    }

    // ---------- Helpers ----------

    private Map<Long, Long> totalsPerSubModule(Long classId) {
        return codelabRepository.countPerSubModuleInClass(classId)
                                .stream()
                                .collect(Collectors.toMap(SubModuleCodelabCount::subModuleId,
                                                          SubModuleCodelabCount::count));
    }

    private long sum(Collection<Long> values) {
        return values.stream().mapToLong(Long::longValue).sum();
    }
}
