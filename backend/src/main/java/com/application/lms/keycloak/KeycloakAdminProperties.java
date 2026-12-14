package com.application.lms.keycloak;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "keycloak.admin")
public record KeycloakAdminProperties(String baseUrl,
                                      String realm,
                                      String clientId,
                                      String clientSecret,
                                      String scope){
    /** A record prints every field by default: the secret must never reach a log. */
    @Override
    public String toString() {
        return "KeycloakAdminProperties[baseUrl=" + baseUrl
                + ", realm=" + realm
                + ", clientId=" + clientId
                + ", clientSecret=****"
                + ", scope=" + scope + "]";
    }
}
