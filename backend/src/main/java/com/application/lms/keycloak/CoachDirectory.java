package com.application.lms.keycloak;

import java.util.List;

public interface CoachDirectory {

    List<KeycloakCoach> findCoaches();
}
