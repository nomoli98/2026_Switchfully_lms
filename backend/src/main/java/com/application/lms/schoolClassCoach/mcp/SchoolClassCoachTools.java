package com.application.lms.schoolClassCoach.mcp;

import com.application.lms.config.CurrentUser;
import com.application.lms.schoolClassCoach.dtos.AssignableCoachResponseDto;
import com.application.lms.schoolClassCoach.service.SchoolClassCoachService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SchoolClassCoachTools {

    private final SchoolClassCoachService schoolClassCoachService;
    private final CurrentUser currentUser;

    public SchoolClassCoachTools(SchoolClassCoachService schoolClassCoachService, CurrentUser currentUser) {
        this.schoolClassCoachService = schoolClassCoachService;
        this.currentUser = currentUser;
    }

    @McpTool(name = "list_assignable_coaches",
            description = "Coach only, and only for a class the logged-in coach teaches. Lists every coach of the "
                    + "school, sorted by name, with keycloakId, name, email and assigned = already a coach of this "
                    + "class. Use the keycloakId with add_coaches_to_class.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public List<AssignableCoachResponseDto> listAssignableCoaches(
            @McpToolParam(description = "Id of the class, from list_my_classes", required = true) Long classId) {
        return schoolClassCoachService.getAssignableCoaches(classId, currentUser.keycloakId());
    }

    @McpTool(name = "add_coaches_to_class",
            description = "Coach only, and only for a class the logged-in coach teaches. Adds one or more coaches to "
                    + "the class; coaches who are already assigned are skipped. Takes keycloakIds from "
                    + "list_assignable_coaches (not the numeric ids). Confirm the names with the user before calling.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = true))
    public String addCoachesToClass(
            @McpToolParam(description = "Id of the class, from list_my_classes", required = true) Long classId,
            @McpToolParam(description = "keycloakId values from list_assignable_coaches, e.g. [\"kc-bob\"]",
                    required = true) List<String> keycloakIds) {
        schoolClassCoachService.addCoaches(classId, keycloakIds, currentUser.keycloakId());
        return "Coaches " + keycloakIds + " are now coaches of class " + classId + ".";
    }

    @McpTool(name = "remove_coach_from_class",
            description = "Coach only, and only for a class the logged-in coach teaches. Removes one coach from the "
                    + "class. Takes the numeric coach id from the coaches list of get_class (not the keycloakId). "
                    + "A class must keep at least one coach. The logged-in coach can remove themselves, and then "
                    + "loses access to the class: warn the user. Confirm with the user before calling.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = true, idempotentHint = false))
    public String removeCoachFromClass(
            @McpToolParam(description = "Id of the class, from list_my_classes", required = true) Long classId,
            @McpToolParam(description = "Numeric id of the coach, from get_class coaches[].id", required = true) Long coachId) {
        schoolClassCoachService.removeCoach(classId, coachId, currentUser.keycloakId());
        return "Coach " + coachId + " was removed from class " + classId + ".";
    }
}