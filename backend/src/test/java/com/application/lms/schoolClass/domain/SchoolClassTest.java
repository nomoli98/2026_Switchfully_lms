package com.application.lms.schoolClass.domain;

import com.application.lms.user.domain.User;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SchoolClassTest {

    private final User coach = new User(1L, "kc-coach", "coach@example.com", "Coach");
    private final User otherCoach = new User(2L, "kc-other", "other@example.com", "Other");
    private final SchoolClass schoolClass = new SchoolClass("Java Fall 2026",
            LocalDate.of(2026, 9, 1),
            LocalDate.of(2027, 1, 31),
            Set.of(coach));

    @Test
    void getId_beforeSaving_isNull() {
        assertThat(schoolClass.getId()).isNull();
    }

    @Test
    void getName() {
        assertThat(schoolClass.getName()).isEqualTo("Java Fall 2026");
    }

    @Test
    void getStartDate() {
        assertThat(schoolClass.getStartDate()).isEqualTo(LocalDate.of(2026, 9, 1));
    }

    @Test
    void getEndDate() {
        assertThat(schoolClass.getEndDate()).isEqualTo(LocalDate.of(2027, 1, 31));
    }

    @Test
    void getCoaches() {
        assertThat(schoolClass.getCoaches()).containsExactly(coach);
    }

    @Test
    void noArgConstructor_forJpa_leavesEverythingEmpty() {
        SchoolClass empty = new SchoolClass();

        assertThat(empty.getId()).isNull();
        assertThat(empty.getName()).isNull();
        assertThat(empty.getCoaches()).isNull();
    }

    // --------------------------------- CLA-4: coaches of a class -------------------------------

    @Test
    void constructor_copiesTheGivenCoaches_soChangingTheOriginalSetDoesNotChangeTheClass() {
        Set<User> givenCoaches = new HashSet<>(Set.of(coach));
        SchoolClass created = classWith(givenCoaches);

        givenCoaches.add(otherCoach);

        assertThat(created.getCoaches()).containsExactly(coach);
    }

    @Test
    void addCoach_addsTheCoachToTheClass() {
        schoolClass.addCoach(otherCoach);

        assertThat(schoolClass.getCoaches()).containsExactlyInAnyOrder(coach, otherCoach);
    }

    @Test
    void addCoach_coachAlreadyInTheClass_keepsHimOnce() {
        schoolClass.addCoach(coach);

        assertThat(schoolClass.getCoaches()).containsExactly(coach);
    }

    @Test
    void removeCoach_removesTheCoachFromTheClass() {
        SchoolClass sharedClass = classWith(Set.of(coach, otherCoach));

        sharedClass.removeCoach(otherCoach);

        assertThat(sharedClass.getCoaches()).containsExactly(coach);
    }

    @Test
    void removeCoach_coachNotInTheClass_changesNothing() {
        schoolClass.removeCoach(otherCoach);

        assertThat(schoolClass.getCoaches()).containsExactly(coach);
    }

    @Test
    void isCoachedBy_keycloakIdOfACoachOfTheClass_isTrue() {
        assertThat(schoolClass.isCoachedBy("kc-coach")).isTrue();
    }

    @Test
    void isCoachedBy_keycloakIdOfSomeoneElse_isFalse() {
        assertThat(schoolClass.isCoachedBy("kc-other")).isFalse();
    }

    private SchoolClass classWith(Set<User> coaches) {
        return new SchoolClass("Class", LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 31), coaches);
    }
}