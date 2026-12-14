package com.application.lms.schoolClass.repository;

import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.user.domain.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class SchoolClassRepositoryTest {

    @Autowired
    private SchoolClassRepository schoolClassRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void findAllByCoachesKeycloakId_returnsOnlyClassesOfThatCoach() {
        User anna = persistUser("kc-anna");
        User bob = persistUser("kc-bob");
        persistClass("Anna 1", Set.of(anna));
        persistClass("Anna 2", Set.of(anna));
        persistClass("Bob only", Set.of(bob));
        flushAndClear();

        List<SchoolClass> result = schoolClassRepository.findAllByCoachesKeycloakId("kc-anna");

        assertThat(result).extracting(SchoolClass::getName).containsExactlyInAnyOrder("Anna 1", "Anna 2");
    }

    @Test
    void findAllByCoachesKeycloakId_classWithSeveralCoaches_isReturnedOnceForEachOfThem() {
        User anna = persistUser("kc-anna");
        User bob = persistUser("kc-bob");
        persistClass("Shared", Set.of(anna, bob));
        flushAndClear();

        assertThat(schoolClassRepository.findAllByCoachesKeycloakId("kc-anna"))
                .extracting(SchoolClass::getName).containsExactly("Shared");
        assertThat(schoolClassRepository.findAllByCoachesKeycloakId("kc-bob"))
                .extracting(SchoolClass::getName).containsExactly("Shared");
    }

    @Test
    void findAllByCoachesKeycloakId_keepsAllCoachesOfTheClass() {
        User anna = persistUser("kc-anna");
        User bob = persistUser("kc-bob");
        persistClass("Shared", Set.of(anna, bob));
        flushAndClear();

        SchoolClass result = schoolClassRepository.findAllByCoachesKeycloakId("kc-anna").getFirst();

        assertThat(result.getCoaches()).extracting(User::getKeycloakId).containsExactlyInAnyOrder("kc-anna", "kc-bob");
    }

    @Test
    void findAllByCoachesKeycloakId_unknownCoach_returnsEmptyList() {
        persistClass("Someone's class", Set.of(persistUser("kc-anna")));
        flushAndClear();

        assertThat(schoolClassRepository.findAllByCoachesKeycloakId("kc-ghost")).isEmpty();
    }

    @Test
    void findAllByCoachesKeycloakId_coachWithoutClasses_returnsEmptyList() {
        persistUser("kc-anna");
        persistClass("Bob's class", Set.of(persistUser("kc-bob")));
        flushAndClear();

        assertThat(schoolClassRepository.findAllByCoachesKeycloakId("kc-anna")).isEmpty();
    }

    // ------------------------------ CLA-4: lock used when removing a coach ----------------------------------

    @Test
    void findLockedById_existingClass_returnsItWithItsCoaches() {
        User anna = persistUser("kc-anna");
        User bob = persistUser("kc-bob");
        Long classId = persistClass("Shared", Set.of(anna, bob)).getId();
        flushAndClear();

        Optional<SchoolClass> result = schoolClassRepository.findLockedById(classId);

        assertThat(result).hasValueSatisfying(found -> {
            assertThat(found.getName()).isEqualTo("Shared");
            assertThat(found.getCoaches()).extracting(User::getKeycloakId)
                    .containsExactlyInAnyOrder("kc-anna", "kc-bob");
        });
    }

    @Test
    void findLockedById_unknownId_returnsEmpty() {
        assertThat(schoolClassRepository.findLockedById(999_999L)).isEmpty();
    }

    private User persistUser(String keycloakId) {
        User user = new User(keycloakId, keycloakId + "@example.com", keycloakId);
        entityManager.persist(user);
        return user;
    }

    private SchoolClass persistClass(String name, Set<User> coaches) {
        SchoolClass schoolClass = new SchoolClass(name, LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 31),
                new HashSet<>(coaches));
        entityManager.persist(schoolClass);
        return schoolClass;
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}