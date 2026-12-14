package com.application.lms.keycloak;

import com.application.lms.exception.CoachDirectoryUnavailableException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

/**
 * Calls the Keycloak Admin API with the backend's own client (client credentials).
 * A new token is asked for every call: simple, and the calls are rare.
 * Neither the token nor the secret is ever written to a log or an error message.
 */
@Component
public class KeycloakAdminClient implements CoachDirectory {

    static final String COACH_ROLE = "coach";
    static final int MAX_USERS = 1000;
    private static final String DISPLAY_NAME_ATTRIBUTE = "displayName";

    private final KeycloakAdminProperties properties;
    private final RestClient restClient;

    @Autowired
    public KeycloakAdminClient(KeycloakAdminProperties properties) {
        this(properties, RestClient.builder());
    }

    KeycloakAdminClient(KeycloakAdminProperties properties, RestClient.Builder restClientBuilder) {
        this.properties = properties;
        this.restClient = restClientBuilder.baseUrl(properties.baseUrl()).build();
    }

    @Override
    public List<KeycloakCoach> findCoaches() {
        String accessToken = requestAccessToken();
        return fetchUsersWithRole(COACH_ROLE, accessToken).stream()
                .filter(user -> StringUtils.hasText(user.email()))
                .map(user -> new KeycloakCoach(user.id(), user.email(), displayNameOf(user)))
                .toList();
    }

    private String requestAccessToken() {
        if (!StringUtils.hasText(properties.clientSecret())) {
            throw new CoachDirectoryUnavailableException(
                    "The Keycloak admin client secret is not configured (KEYCLOAK_ADMIN_CLIENT_SECRET)");
        }

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", properties.clientId());
        form.add("client_secret", properties.clientSecret());
        if (StringUtils.hasText(properties.scope())) {
            form.add("scope", properties.scope());
        }

        TokenResponse response;
        try {
            response = restClient.post()
                    .uri("/realms/{realm}/protocol/openid-connect/token", properties.realm())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(TokenResponse.class);
        } catch (RestClientException exception) {
            throw new CoachDirectoryUnavailableException(
                    "Could not get a Keycloak admin token: " + exception.getMessage(), exception);
        }

        if (response == null || !StringUtils.hasText(response.accessToken())) {
            throw new CoachDirectoryUnavailableException("Keycloak answered without an access token");
        }
        return response.accessToken();
    }

    private List<KeycloakUserRepresentation> fetchUsersWithRole(String role, String accessToken) {
        try {
            KeycloakUserRepresentation[] users = restClient.get()
                    .uri("/admin/realms/{realm}/roles/{role}/users?briefRepresentation=false&first=0&max={max}",
                            properties.realm(), role, MAX_USERS)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .retrieve()
                    .body(KeycloakUserRepresentation[].class);
            return users == null ? List.of() : List.of(users);
        } catch (RestClientException exception) {
            throw new CoachDirectoryUnavailableException(
                    "Could not read the users with the " + role + " role: " + exception.getMessage(), exception);
        }
    }

    private static String displayNameOf(KeycloakUserRepresentation user) {
        List<String> values = user.attributes() == null ? null : user.attributes().get(DISPLAY_NAME_ATTRIBUTE);
        if (values != null) {
            for (String value : values) {
                if (StringUtils.hasText(value)) {
                    return value.trim();
                }
            }
        }
        return emailPrefix(user.email());
    }

    private static String emailPrefix(String email) {
        int at = email.indexOf('@');
        return at > 0 ? email.substring(0, at) : email;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record TokenResponse(@JsonProperty("access_token") String accessToken) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record KeycloakUserRepresentation(String id, String email, Map<String, List<String>> attributes) {
    }
}