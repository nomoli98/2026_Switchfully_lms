package com.application.lms.schoolClassCoach.service;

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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
@Validated
public class SchoolClassCoachService {

    static final String LAST_COACH_MESSAGE = "A class must keep at least one coach";

    private final SchoolClassRepository schoolClassRepository;
    private final UserRepository userRepository;
    private final CoachDirectory coachDirectory;

    public SchoolClassCoachService(SchoolClassRepository schoolClassRepository,
                                   UserRepository userRepository,
                                   CoachDirectory coachDirectory) {
        this.schoolClassRepository = schoolClassRepository;
        this.userRepository = userRepository;
        this.coachDirectory = coachDirectory;
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('coach')")
    public List<AssignableCoachResponseDto> getAssignableCoaches(Long classId, String callerKeycloakId) {
        SchoolClass schoolClass = findClass(classId);
        checkIsCoachOf(schoolClass, callerKeycloakId);

        return coachDirectory.findCoaches().stream()
                             .map(coach -> new AssignableCoachResponseDto(coach.keycloakId(),
                                                                          coach.displayName(),
                                                                          coach.email(),
                                                                          schoolClass.isCoachedBy(coach.keycloakId())))
                             .sorted(Comparator.comparing(AssignableCoachResponseDto::displayName,
                                                          String.CASE_INSENSITIVE_ORDER))
                             .toList();
    }

    @PreAuthorize("hasAuthority('coach')")
    public void addCoaches(Long classId, List<String> keycloakIds, String callerKeycloakId) {
        SchoolClass schoolClass = findClass(classId);
        checkIsCoachOf(schoolClass, callerKeycloakId);

        Map<String, KeycloakCoach> coachesByKeycloakId = coachDirectory.findCoaches().stream()
                                                                       .collect(Collectors.toMap(KeycloakCoach::keycloakId,
                                                                                                 Function.identity()));

        for (String keycloakId : keycloakIds) {
            if (!coachesByKeycloakId.containsKey(keycloakId)) {
                throw new IllegalArgumentException("User " + keycloakId + " is not a coach");
            }
        }

        for (String keycloakId : keycloakIds) {
            if (!schoolClass.isCoachedBy(keycloakId)) {
                schoolClass.addCoach(findOrCreateUser(coachesByKeycloakId.get(keycloakId)));
            }
        }
    }

    @PreAuthorize("hasAuthority('coach')")
    public void removeCoach(Long classId, Long coachId, String callerKeycloakId) {
        SchoolClass schoolClass = schoolClassRepository.findLockedById(classId)
                                                       .orElseThrow(() -> new ClassNotFoundException(classId));
        checkIsCoachOf(schoolClass, callerKeycloakId);

        User coach = schoolClass.getCoaches().stream()
                                .filter(candidate -> candidate.getId().equals(coachId))
                                .findFirst()
                                .orElseThrow(() -> new CoachNotInClassException(classId, coachId));

        if (schoolClass.getCoaches().size() == 1) {
            throw new ConflictException(LAST_COACH_MESSAGE);
        }
        schoolClass.removeCoach(coach);
    }

    private SchoolClass findClass(Long classId) {
        return schoolClassRepository.findById(classId)
                                    .orElseThrow(() -> new ClassNotFoundException(classId));
    }

    private void checkIsCoachOf(SchoolClass schoolClass, String keycloakId) {
        if (!schoolClass.isCoachedBy(keycloakId)) {
            throw new AccessDeniedException("Only a coach of this class can manage its coaches");
        }
    }

    private User findOrCreateUser(KeycloakCoach coach) {
        return userRepository.findByKeycloakId(coach.keycloakId())
                             .orElseGet(() -> userRepository.save(
                                     new User(coach.keycloakId(), coach.email(), coach.displayName())));
    }
}