package com.application.lms.keycloak;

import com.application.lms.exception.CoachDirectoryUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withUnauthorizedRequest;

class KeycloakAdminClientTest {

    private static final String BASE_URL = "http://localhost:8180";
    private static final String TOKEN_URL = BASE_URL + "/realms/lms/protocol/openid-connect/token";
    private static final String COACHES_URL = BASE_URL
            + "/admin/realms/lms/roles/coach/users?briefRepresentation=false&first=0&max=1000";
    private static final String TOKEN_JSON = """
            {"access_token": "fake-token", "expires_in": 300, "token_type": "Bearer"}
            """;

    private MockRestServiceServer server;
    private KeycloakAdminClient client;

    @BeforeEach
    void setUp() {
        createClient("test-secret", "");
    }

    @Test
    void findCoaches_getsATokenThenTheUsersWithTheCoachRole_andMapsThem() {
        server.expect(requestTo(TOKEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(content().formData(form("grant_type", "client_credentials",
                        "client_id", "backend-service",
                        "client_secret", "test-secret")))
                .andRespond(withSuccess(TOKEN_JSON, MediaType.APPLICATION_JSON));
        server.expect(requestTo(COACHES_URL))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer fake-token"))
                .andRespond(withSuccess("""
                      [{"id": "kc-anna", "username": "anna", "email": "anna@example.com",
                        "enabled": true, "attributes": {"displayName": ["Anna Coach"]}}]
                      """, MediaType.APPLICATION_JSON));

        List<KeycloakCoach> coaches = client.findCoaches();

        assertThat(coaches).containsExactly(new KeycloakCoach("kc-anna", "anna@example.com", "Anna Coach"));
        server.verify();
    }

    @Test
    void findCoaches_withAScope_sendsItWhenAskingTheToken() {
        createClient("test-secret", "kc-admin-api");
        server.expect(requestTo(TOKEN_URL))
                .andExpect(content().formData(form("grant_type", "client_credentials",
                        "client_id", "backend-service",
                        "client_secret", "test-secret",
                        "scope", "kc-admin-api")))
                .andRespond(withSuccess(TOKEN_JSON, MediaType.APPLICATION_JSON));
        server.expect(requestTo(COACHES_URL))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        client.findCoaches();

        server.verify();
    }

    @Test
    void findCoaches_noCoachInKeycloak_returnsEmptyList() {
        expectToken();
        server.expect(requestTo(COACHES_URL))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        assertThat(client.findCoaches()).isEmpty();
        server.verify();
    }

    @Test
    void findCoaches_withoutDisplayNameAttribute_usesThePartOfTheEmailBeforeTheAt() {
        expectToken();
        expectCoaches("""
                [{"id": "kc-bob", "email": "bob.martin@example.com"}]
                """);

        assertThat(client.findCoaches())
                .containsExactly(new KeycloakCoach("kc-bob", "bob.martin@example.com", "bob.martin"));
    }

    @Test
    void findCoaches_withBlankDisplayName_usesThePartOfTheEmailBeforeTheAt() {
        expectToken();
        expectCoaches("""
                [{"id": "kc-bob", "email": "bob@example.com", "attributes": {"displayName": ["   "]}}]
                """);

        assertThat(client.findCoaches()).extracting(KeycloakCoach::displayName).containsExactly("bob");
    }

    @Test
    void findCoaches_trimsTheDisplayName() {
        expectToken();
        expectCoaches("""
                [{"id": "kc-anna", "email": "anna@example.com", "attributes": {"displayName": ["  Anna  "]}}]
                """);

        assertThat(client.findCoaches()).extracting(KeycloakCoach::displayName).containsExactly("Anna");
    }

    @Test
    void findCoaches_leavesOutUsersWithoutEmail() {
        expectToken();
        expectCoaches("""
                [{"id": "kc-no-email"},
                 {"id": "kc-blank-email", "email": ""},
                 {"id": "kc-anna", "email": "anna@example.com", "attributes": {"displayName": ["Anna"]}}]
                """);

        assertThat(client.findCoaches()).extracting(KeycloakCoach::keycloakId).containsExactly("kc-anna");
    }

    @Test
    void findCoaches_withoutSecret_failsWithoutCallingKeycloak() {
        createClient("", "");

        assertThatThrownBy(() -> client.findCoaches())
                .isInstanceOf(CoachDirectoryUnavailableException.class)
                .hasMessageContaining("secret is not configured");
        server.verify();
    }

    @Test
    void findCoaches_tokenRefused_failsAndNeverAsksTheUsers() {
        server.expect(requestTo(TOKEN_URL)).andRespond(withUnauthorizedRequest());

        assertThatThrownBy(() -> client.findCoaches())
                .isInstanceOf(CoachDirectoryUnavailableException.class)
                .hasMessageContaining("token");
        server.verify();
    }

    @Test
    void findCoaches_tokenResponseWithoutAccessToken_fails() {
        server.expect(requestTo(TOKEN_URL)).andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.findCoaches())
                .isInstanceOf(CoachDirectoryUnavailableException.class);
        server.verify();
    }

    @Test
    void findCoaches_usersCallFails_fails() {
        expectToken();
        server.expect(requestTo(COACHES_URL)).andRespond(withServerError());

        assertThatThrownBy(() -> client.findCoaches())
                .isInstanceOf(CoachDirectoryUnavailableException.class)
                .hasMessageContaining("coach");
        server.verify();
    }

    // --------------------------------helpers --------------------------------

    private void createClient(String clientSecret, String scope) {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new KeycloakAdminClient(
                new KeycloakAdminProperties(BASE_URL, "lms", "backend-service", clientSecret, scope),
                builder);
    }

    private void expectToken() {
        server.expect(requestTo(TOKEN_URL)).andRespond(withSuccess(TOKEN_JSON, MediaType.APPLICATION_JSON));
    }

    private void expectCoaches(String json) {
        server.expect(requestTo(COACHES_URL)).andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }

    private static MultiValueMap<String, String> form(String... keysAndValues) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            form.add(keysAndValues[i], keysAndValues[i + 1]);
        }
        return form;
    }
}