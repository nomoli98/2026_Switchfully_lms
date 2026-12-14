package com.application.lms.codelabProgress.service;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.classEnrollment.repository.ClassEnrollmentRepository;
import com.application.lms.codelab.repository.CodelabRepository;
import com.application.lms.codelabProgress.dtos.ClassProgressDto;
import com.application.lms.codelabProgress.dtos.ClassStructureRow;
import com.application.lms.codelabProgress.dtos.CourseProgressDto;
import com.application.lms.codelabProgress.dtos.ModuleProgressDto;
import com.application.lms.codelabProgress.dtos.StudentProgressDto;
import com.application.lms.codelabProgress.dtos.StudentProgressOverviewDto;
import com.application.lms.codelabProgress.dtos.StudentSubModuleDoneCount;
import com.application.lms.codelabProgress.dtos.SubModuleCodelabCount;
import com.application.lms.codelabProgress.dtos.SubModuleProgressDto;
import com.application.lms.codelabProgress.mapper.CodelabProgressMapper;
import com.application.lms.codelabProgress.repository.CodelabProgressRepository;
import com.application.lms.exception.notFound.ClassNotFoundException;
import com.application.lms.exception.notFound.EnrollmentNotFoundException;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClass.repository.SchoolClassRepository;
import com.application.lms.schoolClassCourse.repository.SchoolClassCourseRepository;
import com.application.lms.user.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static com.application.lms.codelabProgress.domain.CodelabProgressStatusEnum.DONE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Class 10 ("Java"):
 * <pre>
 *  Backend (30)       -> Basics (20)       -> Variables (1): 2 codelabs, Loops (2): 1 codelab
 *                     -> OOP (21)          -> Classes (3): 1 codelab
 *  Frontend (31)      -> Basics (20, the same module as in Backend)
 *                     -> Angular (22)      -> Components (4): 1 codelab
 *                     -> Empty module (23, no submodules)
 *  Empty course (32)  (no modules)
 * </pre>
 * So the class has 5 codelabs.
 */
@ExtendWith(MockitoExtension.class)
class CodelabProgressServiceAveragesTest {

    private static final Long CLASS_ID = 10L;
    private static final Long VARIABLES = 1L;
    private static final Long LOOPS = 2L;
    private static final Long CLASSES = 3L;
    private static final Long COMPONENTS = 4L;

    @Mock
    private CodelabRepository codelabRepository;

    @Mock
    private CodelabProgressRepository codelabProgressRepository;

    @Mock
    private ClassEnrollmentRepository classEnrollmentRepository;

    @Mock
    private SchoolClassRepository schoolClassRepository;

    @Mock
    private SchoolClassCourseRepository schoolClassCourseRepository;

    private CodelabProgressService codelabProgressService;

    private SchoolClass java;
    private User anna;
    private User bob;
    private User carl;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-09T10:00:00Z"), ZoneOffset.UTC);
        codelabProgressService = new CodelabProgressService(codelabRepository,
                                                            codelabProgressRepository,
                                                            classEnrollmentRepository,
                                                            schoolClassRepository,
                                                            schoolClassCourseRepository,
                                                            new CodelabProgressMapper(),
                                                            clock);
        java = schoolClass(CLASS_ID, "Java");
        anna = student(1L, "Anna");
        bob = student(2L, "Bob");
        carl = student(3L, "Carl");
    }

    // ---------- getClassProgress ----------

    @Test
    void getClassProgress_givesEveryStudentTheShareOfDoneCodelabsOfTheClass() {
        givenClass(java);
        givenTotals();
        givenStudents(CLASS_ID, anna, bob, carl);
        when(codelabProgressRepository.countPerStudentAndSubModule(CLASS_ID, DONE)).thenReturn(List.of(
                new StudentSubModuleDoneCount(1L, VARIABLES, 2L),
                new StudentSubModuleDoneCount(1L, COMPONENTS, 1L),
                new StudentSubModuleDoneCount(2L, LOOPS, 1L)));

        ClassProgressDto result = codelabProgressService.getClassProgress(CLASS_ID);

        // Anna 3/5 = 60, Bob 1/5 = 20, Carl 0/5 = 0, average (60 + 20 + 0) / 3 = 26.67
        assertThat(result).isEqualTo(new ClassProgressDto(CLASS_ID, "Java", 27, List.of(
                new StudentProgressDto(1L, "Anna", 60),
                new StudentProgressDto(2L, "Bob", 20),
                new StudentProgressDto(3L, "Carl", 0))));
    }

    @Test
    void getClassProgress_sortsTheStudentsByName() {
        givenClass(java);
        givenTotals();
        givenStudents(CLASS_ID, carl, anna, bob);
        when(codelabProgressRepository.countPerStudentAndSubModule(CLASS_ID, DONE)).thenReturn(List.of());

        assertThat(codelabProgressService.getClassProgress(CLASS_ID).students())
                .extracting(StudentProgressDto::displayName)
                .containsExactly("Anna", "Bob", "Carl");
    }

    @Test
    void getClassProgress_everythingDone_is100() {
        givenClass(java);
        givenTotals();
        givenStudents(CLASS_ID, anna);
        when(codelabProgressRepository.countPerStudentAndSubModule(CLASS_ID, DONE)).thenReturn(List.of(
                new StudentSubModuleDoneCount(1L, VARIABLES, 2L),
                new StudentSubModuleDoneCount(1L, LOOPS, 1L),
                new StudentSubModuleDoneCount(1L, CLASSES, 1L),
                new StudentSubModuleDoneCount(1L, COMPONENTS, 1L)));

        ClassProgressDto result = codelabProgressService.getClassProgress(CLASS_ID);

        assertThat(result.students()).containsExactly(new StudentProgressDto(1L, "Anna", 100));
        assertThat(result.averagePercentage()).isEqualTo(100);
    }

    @Test
    void getClassProgress_roundsToTheNearestWholePercentage() {
        givenClass(java);
        when(codelabRepository.countPerSubModuleInClass(CLASS_ID)).thenReturn(List.of(
                new SubModuleCodelabCount(VARIABLES, 3L)));
        givenStudents(CLASS_ID, anna, bob);
        when(codelabProgressRepository.countPerStudentAndSubModule(CLASS_ID, DONE)).thenReturn(List.of(
                new StudentSubModuleDoneCount(1L, VARIABLES, 1L),
                new StudentSubModuleDoneCount(2L, VARIABLES, 2L)));

        assertThat(codelabProgressService.getClassProgress(CLASS_ID).students()).containsExactly(
                new StudentProgressDto(1L, "Anna", 33),
                new StudentProgressDto(2L, "Bob", 67));
    }

    @Test
    void getClassProgress_ignoresDoneCodelabsOfSubModulesNoLongerInTheClass() {
        givenClass(java);
        givenTotals();
        givenStudents(CLASS_ID, anna);
        when(codelabProgressRepository.countPerStudentAndSubModule(CLASS_ID, DONE)).thenReturn(List.of(
                new StudentSubModuleDoneCount(1L, VARIABLES, 1L),
                new StudentSubModuleDoneCount(1L, 99L, 4L)));

        assertThat(codelabProgressService.getClassProgress(CLASS_ID).students())
                .containsExactly(new StudentProgressDto(1L, "Anna", 20));
    }

    @Test
    void getClassProgress_ignoresProgressOfStudentsNotInTheClassAnymore() {
        givenClass(java);
        givenTotals();
        givenStudents(CLASS_ID, anna);
        when(codelabProgressRepository.countPerStudentAndSubModule(CLASS_ID, DONE)).thenReturn(List.of(
                new StudentSubModuleDoneCount(3L, VARIABLES, 2L)));

        assertThat(codelabProgressService.getClassProgress(CLASS_ID).students())
                .containsExactly(new StudentProgressDto(1L, "Anna", 0));
    }

    @Test
    void getClassProgress_classWithoutCodelabs_givesEveryone0() {
        givenClass(java);
        when(codelabRepository.countPerSubModuleInClass(CLASS_ID)).thenReturn(List.of());
        givenStudents(CLASS_ID, anna, bob);
        when(codelabProgressRepository.countPerStudentAndSubModule(CLASS_ID, DONE)).thenReturn(List.of());

        ClassProgressDto result = codelabProgressService.getClassProgress(CLASS_ID);

        assertThat(result.students()).extracting(StudentProgressDto::percentage).containsExactly(0, 0);
        assertThat(result.averagePercentage()).isZero();
    }

    @Test
    void getClassProgress_classWithoutStudents_hasNoStudentsAndAverage0() {
        givenClass(java);
        givenTotals();
        givenStudents(CLASS_ID);
        when(codelabProgressRepository.countPerStudentAndSubModule(CLASS_ID, DONE)).thenReturn(List.of());

        assertThat(codelabProgressService.getClassProgress(CLASS_ID))
                .isEqualTo(new ClassProgressDto(CLASS_ID, "Java", 0, List.of()));
    }

    @Test
    void getClassProgress_unknownClass_throwsNotFound() {
        when(schoolClassRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> codelabProgressService.getClassProgress(99L))
                .isInstanceOf(ClassNotFoundException.class)
                .hasMessage("No class was found for id: 99");
    }

    // ---------- getProgressOfCoachClasses ----------

    @Test
    void getProgressOfCoachClasses_returnsTheProgressOfEveryClassOfTheCoach() {
        SchoolClass dotnet = schoolClass(11L, ".NET");
        when(schoolClassRepository.findAllByCoachesKeycloakId("kc-coach")).thenReturn(List.of(java, dotnet));
        givenTotals();
        givenStudents(CLASS_ID, anna);
        when(codelabProgressRepository.countPerStudentAndSubModule(CLASS_ID, DONE)).thenReturn(List.of(
                new StudentSubModuleDoneCount(1L, VARIABLES, 2L)));
        when(codelabRepository.countPerSubModuleInClass(11L)).thenReturn(List.of(new SubModuleCodelabCount(50L, 2L)));
        givenStudents(11L, bob);
        when(codelabProgressRepository.countPerStudentAndSubModule(11L, DONE)).thenReturn(List.of(
                new StudentSubModuleDoneCount(2L, 50L, 1L)));

        List<ClassProgressDto> result = codelabProgressService.getProgressOfCoachClasses("kc-coach");

        assertThat(result).containsExactly(
                new ClassProgressDto(CLASS_ID, "Java", 40, List.of(new StudentProgressDto(1L, "Anna", 40))),
                new ClassProgressDto(11L, ".NET", 50, List.of(new StudentProgressDto(2L, "Bob", 50))));
    }

    @Test
    void getProgressOfCoachClasses_coachWithoutClasses_returnsEmptyList() {
        when(schoolClassRepository.findAllByCoachesKeycloakId("kc-coach")).thenReturn(List.of());

        assertThat(codelabProgressService.getProgressOfCoachClasses("kc-coach")).isEmpty();
    }

    // ---------- getStudentProgress ----------

    @Test
    void getStudentProgress_givesThePercentageOfEveryCourseModuleAndSubModule() {
        givenTotals();
        givenStructure();
        when(codelabProgressRepository.countPerSubModuleForStudent(CLASS_ID, 1L, DONE)).thenReturn(List.of(
                new StudentSubModuleDoneCount(1L, VARIABLES, 2L),
                new StudentSubModuleDoneCount(1L, COMPONENTS, 1L)));

        StudentProgressOverviewDto result = codelabProgressService.getStudentProgress(CLASS_ID, 1L);

        assertThat(result).isEqualTo(new StudentProgressOverviewDto(1L, CLASS_ID, 3, 5, 60,
                List.of(
                        new CourseProgressDto(30L, "Backend", 2, 4, 50),
                        new CourseProgressDto(31L, "Frontend", 3, 4, 75),
                        new CourseProgressDto(32L, "Empty course", 0, 0, 0)),
                List.of(
                        new ModuleProgressDto(20L, "Basics", 30L, 2, 3, 67),
                        new ModuleProgressDto(21L, "OOP", 30L, 0, 1, 0),
                        new ModuleProgressDto(20L, "Basics", 31L, 2, 3, 67),
                        new ModuleProgressDto(22L, "Angular", 31L, 1, 1, 100),
                        new ModuleProgressDto(23L, "Empty module", 31L, 0, 0, 0)),
                List.of(
                        new SubModuleProgressDto(VARIABLES, "Variables", 20L, 2, 2, 100),
                        new SubModuleProgressDto(LOOPS, "Loops", 20L, 0, 1, 0),
                        new SubModuleProgressDto(CLASSES, "Classes", 21L, 0, 1, 0),
                        new SubModuleProgressDto(COMPONENTS, "Components", 22L, 1, 1, 100))));
    }

    @Test
    void getStudentProgress_moduleInTwoCourses_isListedOnceForEachCourse_butItsSubModulesOnlyOnce() {
        givenTotals();
        givenStructure();
        when(codelabProgressRepository.countPerSubModuleForStudent(CLASS_ID, 1L, DONE)).thenReturn(List.of());

        StudentProgressOverviewDto result = codelabProgressService.getStudentProgress(CLASS_ID, 1L);

        assertThat(result.modules()).filteredOn(module -> module.id().equals(20L))
                                    .extracting(ModuleProgressDto::courseId)
                                    .containsExactly(30L, 31L);
        assertThat(result.subModules()).extracting(SubModuleProgressDto::id)
                                       .containsExactly(VARIABLES, LOOPS, CLASSES, COMPONENTS);
    }

    @Test
    void getStudentProgress_moduleInTwoCourses_countsOnlyOnceForTheClass() {
        givenTotals();
        givenStructure();
        when(codelabProgressRepository.countPerSubModuleForStudent(CLASS_ID, 1L, DONE)).thenReturn(List.of(
                new StudentSubModuleDoneCount(1L, VARIABLES, 2L),
                new StudentSubModuleDoneCount(1L, LOOPS, 1L)));

        StudentProgressOverviewDto result = codelabProgressService.getStudentProgress(CLASS_ID, 1L);

        // Basics is in both courses, but the class still has 5 codelabs of which 3 are done
        assertThat(result.done()).isEqualTo(3);
        assertThat(result.total()).isEqualTo(5);
        assertThat(result.percentage()).isEqualTo(60);
    }

    @Test
    void getStudentProgress_keepsTheOrderOfTheStructure() {
        givenTotals();
        givenStructure();
        when(codelabProgressRepository.countPerSubModuleForStudent(CLASS_ID, 1L, DONE)).thenReturn(List.of());

        StudentProgressOverviewDto result = codelabProgressService.getStudentProgress(CLASS_ID, 1L);

        assertThat(result.courses()).extracting(CourseProgressDto::name)
                                    .containsExactly("Backend", "Frontend", "Empty course");
        assertThat(result.modules()).extracting(ModuleProgressDto::name)
                                    .containsExactly("Basics", "OOP", "Basics", "Angular", "Empty module");
        assertThat(result.subModules()).extracting(SubModuleProgressDto::name)
                                       .containsExactly("Variables", "Loops", "Classes", "Components");
    }

    @Test
    void getStudentProgress_nothingDone_isEverywhere0() {
        givenTotals();
        givenStructure();
        when(codelabProgressRepository.countPerSubModuleForStudent(CLASS_ID, 1L, DONE)).thenReturn(List.of());

        StudentProgressOverviewDto result = codelabProgressService.getStudentProgress(CLASS_ID, 1L);

        assertThat(result.percentage()).isZero();
        assertThat(result.courses()).extracting(CourseProgressDto::percentage).containsOnly(0);
        assertThat(result.modules()).extracting(ModuleProgressDto::percentage).containsOnly(0);
        assertThat(result.subModules()).extracting(SubModuleProgressDto::percentage).containsOnly(0);
    }

    @Test
    void getStudentProgress_ignoresDoneCodelabsOfSubModulesNoLongerInTheClass() {
        givenTotals();
        givenStructure();
        when(codelabProgressRepository.countPerSubModuleForStudent(CLASS_ID, 1L, DONE)).thenReturn(List.of(
                new StudentSubModuleDoneCount(1L, COMPONENTS, 1L),
                new StudentSubModuleDoneCount(1L, 99L, 4L)));

        StudentProgressOverviewDto result = codelabProgressService.getStudentProgress(CLASS_ID, 1L);

        assertThat(result.done()).isEqualTo(1);
        assertThat(result.percentage()).isEqualTo(20);
    }

    @Test
    void getStudentProgress_classWithoutCourses_returnsAnEmptyOverview() {
        when(codelabRepository.countPerSubModuleInClass(CLASS_ID)).thenReturn(List.of());
        when(schoolClassCourseRepository.findStructureOfClass(CLASS_ID)).thenReturn(List.of());
        when(codelabProgressRepository.countPerSubModuleForStudent(CLASS_ID, 1L, DONE)).thenReturn(List.of());

        assertThat(codelabProgressService.getStudentProgress(CLASS_ID, 1L))
                .isEqualTo(new StudentProgressOverviewDto(1L, CLASS_ID, 0, 0, 0, List.of(), List.of(), List.of()));
    }

    // ---------- getMyProgress ----------

    @Test
    void getMyProgress_usesTheCurrentClassOfTheStudent() {
        when(classEnrollmentRepository.findByStudent_KeycloakIdAndLeftAtIsNull("kc-1"))
                .thenReturn(Optional.of(new ClassEnrollment(anna, java, LocalDate.of(2026, 9, 1), null)));
        givenTotals();
        givenStructure();
        when(codelabProgressRepository.countPerSubModuleForStudent(CLASS_ID, 1L, DONE)).thenReturn(List.of(
                new StudentSubModuleDoneCount(1L, VARIABLES, 1L)));

        StudentProgressOverviewDto result = codelabProgressService.getMyProgress("kc-1");

        assertThat(result.studentId()).isEqualTo(1L);
        assertThat(result.classId()).isEqualTo(CLASS_ID);
        assertThat(result.percentage()).isEqualTo(20);
    }

    @Test
    void getMyProgress_studentWithoutCurrentClass_throwsNotFound() {
        when(classEnrollmentRepository.findByStudent_KeycloakIdAndLeftAtIsNull("kc-1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> codelabProgressService.getMyProgress("kc-1"))
                .isInstanceOf(EnrollmentNotFoundException.class)
                .hasMessage("No current class enrollment was found for student: kc-1");
        verify(schoolClassCourseRepository, never()).findStructureOfClass(CLASS_ID);
    }

    // ---------- helpers ----------

    private void givenClass(SchoolClass schoolClass) {
        when(schoolClassRepository.findById(schoolClass.getId())).thenReturn(Optional.of(schoolClass));
    }

    private void givenTotals() {
        when(codelabRepository.countPerSubModuleInClass(CLASS_ID)).thenReturn(List.of(
                new SubModuleCodelabCount(VARIABLES, 2L),
                new SubModuleCodelabCount(LOOPS, 1L),
                new SubModuleCodelabCount(CLASSES, 1L),
                new SubModuleCodelabCount(COMPONENTS, 1L)));
    }

    private void givenStructure() {
        when(schoolClassCourseRepository.findStructureOfClass(CLASS_ID)).thenReturn(List.of(
                new ClassStructureRow(30L, "Backend", 20L, "Basics", VARIABLES, "Variables"),
                new ClassStructureRow(30L, "Backend", 20L, "Basics", LOOPS, "Loops"),
                new ClassStructureRow(30L, "Backend", 21L, "OOP", CLASSES, "Classes"),
                new ClassStructureRow(31L, "Frontend", 20L, "Basics", VARIABLES, "Variables"),
                new ClassStructureRow(31L, "Frontend", 20L, "Basics", LOOPS, "Loops"),
                new ClassStructureRow(31L, "Frontend", 22L, "Angular", COMPONENTS, "Components"),
                new ClassStructureRow(31L, "Frontend", 23L, "Empty module", null, null),
                new ClassStructureRow(32L, "Empty course", null, null, null, null)));
    }

    private void givenStudents(Long classId, User... students) {
        List<ClassEnrollment> enrollments = Arrays.stream(students)
                                                  .map(student -> new ClassEnrollment(student, java,
                                                                                      LocalDate.of(2026, 9, 1), null))
                                                  .toList();
        when(classEnrollmentRepository.findAllBySchoolClass_IdAndLeftAtIsNull(classId)).thenReturn(enrollments);
    }

    private SchoolClass schoolClass(Long id, String name) {
        SchoolClass schoolClass = new SchoolClass(name, LocalDate.of(2026, 9, 1), LocalDate.of(2027, 6, 1), new HashSet<>());
        ReflectionTestUtils.setField(schoolClass, "id", id);
        return schoolClass;
    }

    private User student(Long id, String name) {
        return new User(id, "kc-" + id, name.toLowerCase() + "@example.com", name);
    }
}
