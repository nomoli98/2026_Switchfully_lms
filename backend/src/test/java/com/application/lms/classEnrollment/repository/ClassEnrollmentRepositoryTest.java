package com.application.lms.classEnrollment.repository;

import com.application.lms.classEnrollment.domain.ClassEnrollment;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.user.domain.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class ClassEnrollmentRepositoryTest {

    private static final LocalDate JOINED = LocalDate.of(2026, 9, 1);

    @Autowired
    private ClassEnrollmentRepository classEnrollmentRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void countBySchoolClass_IdAndLeftAtIsNull_countsOnlyStudentsStillInTheClass() {
        SchoolClass schoolClass = persistClass("Java");
        enroll("kc-s1", schoolClass, null);
        enroll("kc-s2", schoolClass, null);
        enroll("kc-s3", schoolClass, LocalDate.of(2026, 10, 15));
        entityManager.flush();

        assertThat(classEnrollmentRepository.countBySchoolClass_IdAndLeftAtIsNull(schoolClass.getId())).isEqualTo(2L);
    }

    @Test
    void countBySchoolClass_IdAndLeftAtIsNull_ignoresStudentsOfOtherClasses() {
        SchoolClass java = persistClass("Java");
        SchoolClass dotnet = persistClass(".NET");
        enroll("kc-s1", java, null);
        enroll("kc-s2", dotnet, null);
        enroll("kc-s3", dotnet, null);
        entityManager.flush();

        assertThat(classEnrollmentRepository.countBySchoolClass_IdAndLeftAtIsNull(java.getId())).isEqualTo(1L);
        assertThat(classEnrollmentRepository.countBySchoolClass_IdAndLeftAtIsNull(dotnet.getId())).isEqualTo(2L);
    }

    @Test
    void countBySchoolClass_IdAndLeftAtIsNull_classWithoutStudents_returnsZero() {
        SchoolClass schoolClass = persistClass("Empty");
        entityManager.flush();

        assertThat(classEnrollmentRepository.countBySchoolClass_IdAndLeftAtIsNull(schoolClass.getId())).isZero();
    }

    @Test
    void countBySchoolClass_IdAndLeftAtIsNull_whenEveryoneLeft_returnsZero() {
        SchoolClass schoolClass = persistClass("Finished");
        enroll("kc-s1", schoolClass, LocalDate.of(2026, 10, 1));
        entityManager.flush();

        assertThat(classEnrollmentRepository.countBySchoolClass_IdAndLeftAtIsNull(schoolClass.getId())).isZero();
    }

    @Test
    void countBySchoolClass_IdAndLeftAtIsNull_unknownClass_returnsZero() {
        assertThat(classEnrollmentRepository.countBySchoolClass_IdAndLeftAtIsNull(999_999L)).isZero();
    }

    private SchoolClass persistClass(String name) {
        SchoolClass schoolClass = new SchoolClass(name, JOINED, LocalDate.of(2027, 1, 31), new HashSet<>(), new HashSet<>());
        entityManager.persist(schoolClass);
        return schoolClass;
    }

    private void enroll(String studentKeycloakId, SchoolClass schoolClass, LocalDate leftAt) {
        User student = new User(studentKeycloakId, studentKeycloakId + "@example.com", studentKeycloakId);
        entityManager.persist(student);
        entityManager.persist(new ClassEnrollment(null, student, schoolClass, JOINED, leftAt));
    }
}
