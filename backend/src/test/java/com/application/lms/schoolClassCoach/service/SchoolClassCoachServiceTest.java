package com.application.lms.schoolClassCoach.service;

import com.application.lms.exception.CoachDirectoryUnavailableException;
import com.application.lms.exception.ConflictException;
import com.application.lms.exception.notFound.ClassNotFoundException;
import com.application.lms.exception.notFound.CoachNotInClassException;
import com.application.lms.keycloak.CoachDirectory;
import com.application.lms.keycloak.KeycloakCoach;
import com.application.lms.schoolClass.domain.SchoolClass;
import com.application.lms.schoolClass.repository.SchoolClassRepository;
import com.application.lms.schoolClassCoach.dtos.AssignableCoachResponseDto;
import com.application.lms.user.domain.User;
import com.application.lms.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SchoolClassCoachServiceTest {

    private static final Long CLASS_ID = 7L;
    private static final String OUTSIDER = "kc-outsider";

    @Mock
    private SchoolClassRepository schoolClassRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CoachDirectory coachDirectory;

    private SchoolClassCoachService service;

    /** Coaches who already logged in: they have an app_user row. */
    private final User anna = new User(1L, "kc-anna", "anna@example.com", "Anna");
    private final User bob = new User(2L, "kc-bob", "bob@example.com", "Bob");

    /** The same coaches as Keycloak sees them, plus Charlie, who never logged in. */
    private final KeycloakCoach annaInKeycloak = new KeycloakCoach("kc-anna", "anna@example.com", "Anna");
    private final KeycloakCoach bobInKeycloak = new KeycloakCoach("kc-bob", "bob@example.com", "bob");
    private final KeycloakCoach charlieInKeycloak = new KeycloakCoach("kc-charlie", "charlie@example.com", "Charlie");

    @BeforeEach
    void setUp() {
        service = new SchoolClassCoachService(schoolClassRepository, userRepository, coachDirectory);
    }

    // -------------------------------- getAssignableCoaches --------------------------------

    @Test
    void getAssignableCoaches_returnsEveryCoachSortedByName_markingThoseAlreadyInTheClass() {
        givenClass(classWith(anna));
        when(coachDirectory.findCoaches()).thenReturn(List.of(charlieInKeycloak, bobInKeycloak, annaInKeycloak));

        List<AssignableCoachResponseDto> result = service.getAssignableCoaches(CLASS_ID, "kc-anna");

        // Case-insensitive: "bob" comes between "Anna" and "Charlie".
        assertThat(result).containsExactly(
                new AssignableCoachResponseDto("kc-anna", "Anna", "anna@example.com", true),
                new AssignableCoachResponseDto("kc-bob", "bob", "bob@example.com", false),
                new AssignableCoachResponseDto("kc-charlie", "Charlie", "charlie@example.com", false));
    }

    @Test
    void getAssignableCoaches_unknownClass_throwsClassNotFound() {
        when(schoolClassRepository.findById(CLASS_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getAssignableCoaches(CLASS_ID, "kc-anna"))
                .isInstanceOf(ClassNotFoundException.class);
        verifyNoInteractions(coachDirectory);
    }

    @Test
    void getAssignableCoaches_callerIsNotACoachOfTheClass_isDenied_withoutAskingKeycloak() {
        givenClass(classWith(anna));

        assertThatThrownBy(() -> service.getAssignableCoaches(CLASS_ID, OUTSIDER))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(coachDirectory);
    }

    @Test
    void getAssignableCoaches_keycloakUnavailable_letsTheErrorThrough() {
        givenClass(classWith(anna));
        when(coachDirectory.findCoaches()).thenThrow(new CoachDirectoryUnavailableException("Keycloak is down"));

        assertThatThrownBy(() -> service.getAssignableCoaches(CLASS_ID, "kc-anna"))
                .isInstanceOf(CoachDirectoryUnavailableException.class);
    }

    // -------------------------------- addCoaches --------------------------------

    @Test
    void addCoaches_coachWhoAlreadyLoggedIn_isAddedToTheClass() {
        SchoolClass schoolClass = classWith(anna);
        givenClass(schoolClass);
        when(coachDirectory.findCoaches()).thenReturn(List.of(annaInKeycloak, bobInKeycloak));
        when(userRepository.findByKeycloakId("kc-bob")).thenReturn(Optional.of(bob));

        service.addCoaches(CLASS_ID, List.of("kc-bob"), "kc-anna");

        assertThat(schoolClass.getCoaches()).containsExactlyInAnyOrder(anna, bob);
        verify(userRepository, never()).save(any());
    }

    @Test
    void addCoaches_coachWhoNeverLoggedIn_isCreatedFromKeycloak_thenAdded() {
        SchoolClass schoolClass = classWith(anna);
        givenClass(schoolClass);
        when(coachDirectory.findCoaches()).thenReturn(List.of(annaInKeycloak, charlieInKeycloak));
        when(userRepository.findByKeycloakId("kc-charlie")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.addCoaches(CLASS_ID, List.of("kc-charlie"), "kc-anna");

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getKeycloakId()).isEqualTo("kc-charlie");
        assertThat(saved.getValue().getEmail()).isEqualTo("charlie@example.com");
        assertThat(saved.getValue().getDisplayName()).isEqualTo("Charlie");
        assertThat(schoolClass.getCoaches()).extracting(User::getKeycloakId)
                .containsExactlyInAnyOrder("kc-anna", "kc-charlie");
    }

    @Test
    void addCoaches_coachAlreadyInTheClass_isIgnoredWithoutError() {
        SchoolClass schoolClass = classWith(anna, bob);
        givenClass(schoolClass);
        when(coachDirectory.findCoaches()).thenReturn(List.of(annaInKeycloak, bobInKeycloak));

        service.addCoaches(CLASS_ID, List.of("kc-bob"), "kc-anna");

        assertThat(schoolClass.getCoaches()).containsExactlyInAnyOrder(anna, bob);
        verifyNoInteractions(userRepository);
    }

    @Test
    void addCoaches_oneIdIsNotACoach_rejectsTheWholeRequest_andChangesNothing() {
        SchoolClass schoolClass = classWith(anna);
        givenClass(schoolClass);
        when(coachDirectory.findCoaches()).thenReturn(List.of(annaInKeycloak, bobInKeycloak));

        assertThatThrownBy(() -> service.addCoaches(CLASS_ID, List.of("kc-bob", "kc-student"), "kc-anna"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("kc-student");
        assertThat(schoolClass.getCoaches()).containsExactly(anna);
        verifyNoInteractions(userRepository);
    }

    @Test
    void addCoaches_unknownClass_throwsClassNotFound() {
        when(schoolClassRepository.findById(CLASS_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addCoaches(CLASS_ID, List.of("kc-bob"), "kc-anna"))
                .isInstanceOf(ClassNotFoundException.class);
        verifyNoInteractions(coachDirectory, userRepository);
    }

    @Test
    void addCoaches_callerIsNotACoachOfTheClass_isDenied() {
        SchoolClass schoolClass = classWith(anna);
        givenClass(schoolClass);

        assertThatThrownBy(() -> service.addCoaches(CLASS_ID, List.of("kc-bob"), OUTSIDER))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(schoolClass.getCoaches()).containsExactly(anna);
        verifyNoInteractions(coachDirectory, userRepository);
    }

    // --------------------------------- removeCoach -------------------------------

    @Test
    void removeCoach_removesTheCoach_usingTheLockedRead() {
        SchoolClass schoolClass = classWith(anna, bob);
        givenLockedClass(schoolClass);

        service.removeCoach(CLASS_ID, 2L, "kc-anna");

        assertThat(schoolClass.getCoaches()).containsExactly(anna);
        verify(schoolClassRepository, never()).findById(any());
    }

    @Test
    void removeCoach_callerRemovesHimself_whileAnotherCoachRemains() {
        SchoolClass schoolClass = classWith(anna, bob);
        givenLockedClass(schoolClass);

        service.removeCoach(CLASS_ID, 1L, "kc-anna");

        assertThat(schoolClass.getCoaches()).containsExactly(bob);
    }

    @Test
    void removeCoach_lastCoach_isRefused_andStaysInTheClass() {
        SchoolClass schoolClass = classWith(anna);
        givenLockedClass(schoolClass);

        assertThatThrownBy(() -> service.removeCoach(CLASS_ID, 1L, "kc-anna"))
                .isInstanceOf(ConflictException.class)
                .hasMessage(SchoolClassCoachService.LAST_COACH_MESSAGE);
        assertThat(schoolClass.getCoaches()).containsExactly(anna);
    }

    @Test
    void removeCoach_coachNotInTheClass_throwsCoachNotInClass() {
        givenLockedClass(classWith(anna, bob));

        assertThatThrownBy(() -> service.removeCoach(CLASS_ID, 99L, "kc-anna"))
                .isInstanceOf(CoachNotInClassException.class)
                .hasMessageContaining("99");
    }

    @Test
    void removeCoach_unknownClass_throwsClassNotFound() {
        when(schoolClassRepository.findLockedById(CLASS_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.removeCoach(CLASS_ID, 2L, "kc-anna"))
                .isInstanceOf(ClassNotFoundException.class);
    }

    @Test
    void removeCoach_callerIsNotACoachOfTheClass_isDenied() {
        SchoolClass schoolClass = classWith(anna, bob);
        givenLockedClass(schoolClass);

        assertThatThrownBy(() -> service.removeCoach(CLASS_ID, 2L, OUTSIDER))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(schoolClass.getCoaches()).containsExactlyInAnyOrder(anna, bob);
    }

    // --------------------------------- helpers -------------------------------

    private SchoolClass classWith(User... coaches) {
        return new SchoolClass("Java Fall 2026", LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 31),
                Set.of(coaches));
    }

    private void givenClass(SchoolClass schoolClass) {
        when(schoolClassRepository.findById(CLASS_ID)).thenReturn(Optional.of(schoolClass));
    }

    private void givenLockedClass(SchoolClass schoolClass) {
        when(schoolClassRepository.findLockedById(CLASS_ID)).thenReturn(Optional.of(schoolClass));
    }
}