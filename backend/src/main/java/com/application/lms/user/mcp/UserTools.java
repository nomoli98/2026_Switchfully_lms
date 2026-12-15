package com.application.lms.user.mcp;

import com.application.lms.config.CurrentUser;
import com.application.lms.user.dtos.UpdateDisplayNameRequestDto;
import com.application.lms.user.dtos.UserKeycloakDto;
import com.application.lms.user.dtos.UserResponseDto;
import com.application.lms.user.service.UserService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class UserTools {

    private final UserService userService;
    private final CurrentUser currentUser;

    public UserTools(UserService userService, CurrentUser currentUser) {
        this.userService = userService;
        this.currentUser = currentUser;
    }

    @McpTool(name = "get_my_profile",
            description = "Students and coaches. Returns the logged-in user's profile: id, email and display name.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public UserResponseDto getMyProfile() {
        return userService.getOrCreateUser(UserKeycloakDto.from(currentUser.jwt()));
    }

    @McpTool(name = "update_my_display_name",
            description = "Students and coaches. Changes the display name of the logged-in user, as shown to coaches "
                    + "and classmates. Confirm the new name with the user before calling.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = true))
    public UserResponseDto updateMyDisplayName(
            @McpToolParam(description = "New display name, max 100 characters", required = true) String displayName) {
        return userService.updateDisplayName(currentUser.keycloakId(), new UpdateDisplayNameRequestDto(displayName));
    }
}