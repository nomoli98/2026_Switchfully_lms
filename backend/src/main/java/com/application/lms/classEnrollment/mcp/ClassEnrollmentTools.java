package com.application.lms.classEnrollment.mcp;

import com.application.lms.classEnrollment.dtos.ClassEnrollmentResponseDto;
import com.application.lms.classEnrollment.service.ClassEnrollmentService;
import com.application.lms.config.CurrentUser;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class ClassEnrollmentTools {
    private final ClassEnrollmentService classEnrollmentService;
    private final CurrentUser currentUser;

    public ClassEnrollmentTools(ClassEnrollmentService classEnrollmentService, CurrentUser currentUser) {
        this.classEnrollmentService = classEnrollmentService;
        this.currentUser = currentUser;
    }

    @McpTool(name = "get_my_class_enrollment",
            description = "Student only. Returns the class the logged-in student is currently enrolled in, "
                    + "with the date they joined. Returns null if the student is not in any class.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
    public ClassEnrollmentResponseDto getMyClassEnrollment() {
        return classEnrollmentService.getCurrentEnrollment(currentUser.keycloakId())
                                     .orElse(null);
    }

    @McpTool(name = "enroll_me_in_class",
            description = "Student only. Enrolls the logged-in student in a class that has not started yet. "
                    + "Get the class id from list_future_classes. If the student is already in another class, "
                    + "they leave that class. Always confirm the class name with the user before calling.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = true, idempotentHint = true))
    public ClassEnrollmentResponseDto enrollMeInClass(
            @McpToolParam(description = "Id of the class to join, from list_future_classes", required = true) Long classId) {
        return classEnrollmentService.enrollStudent(currentUser.keycloakId(), classId);
    }
}