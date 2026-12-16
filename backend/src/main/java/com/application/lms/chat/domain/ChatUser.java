package com.application.lms.chat.domain;

import java.util.Set;

/** The logged-in user. The token is forwarded to /mcp, so every tool runs with the rights of this user. */
public record ChatUser(String keycloakId, String token, Set<String> roles) {

    public boolean isCoach() {
        return roles.contains("coach");
    }

    public boolean isStudent() {
        return roles.contains("student");
    }

    /** A record prints every field by default: the token must never reach a log. */
    @Override
    public String toString() {
        return "ChatUser[keycloakId=" + keycloakId + ", token=****, roles=" + roles + "]";
    }
}
